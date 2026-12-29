package com.dianli.dc.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dianli.dc.common.BizException;
import com.dianli.dc.common.DeviceImportRow;
import com.dianli.dc.common.OccupyUtils;
import com.dianli.dc.dto.ImportError;
import com.dianli.dc.dto.ImportResult;
import com.dianli.dc.entity.DcRack;
import com.dianli.dc.entity.DcRegion;
import com.dianli.dc.entity.DcRoom;
import com.dianli.dc.mapper.DcDeviceUnitMapper;
import com.dianli.dc.mapper.DcRackMapper;
import com.dianli.dc.mapper.DcRegionMapper;
import com.dianli.dc.mapper.DcRoomMapper;
import com.dianli.dc.mapper.UnitConflictRow;
import com.alibaba.excel.EasyExcel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 设备导入服务：逐行校验、坏行收集不中断、好行入库；
 * 机房/区域/机架按名称 find-or-create；文件内部同一机架的机位用内存 Map 互相校验
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceImportService {

    private final DeviceService deviceService;
    private final DcRoomMapper roomMapper;
    private final DcRegionMapper regionMapper;
    private final DcRackMapper rackMapper;
    private final DcDeviceUnitMapper deviceUnitMapper;

    /**
     * 导入设备 Excel
     *
     * @param file multipart 文件
     * @return 导入结果：成功条数 + 错误明细
     */
    public ImportResult importDevices(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BizException.of(400, "导入文件不能为空");
        }
        List<DeviceImportRow> rows = parseRows(file);

        ImportResult result = new ImportResult();
        List<ImportError> errors = new ArrayList<>();
        result.setErrors(errors);

        // 文件内上架单号去重
        Set<String> fileShelfNos = new HashSet<>();
        // 按名称缓存已 find-or-create 的基础数据：避免重复查库
        Map<String, DcRoom> roomCache = new HashMap<>();
        Map<String, DcRegion> regionCache = new HashMap<>();
        Map<String, DcRack> rackCache = new HashMap<>();
        // 文件内部已占机位：rackId -> (unitNo -> 占用者描述)，用于同一机架的行间冲突校验
        Map<Long, Map<Integer, String>> occupiedMap = new HashMap<>();

        for (DeviceImportRow row : rows) {
            try {
                importOneRow(row, fileShelfNos, roomCache, regionCache, rackCache, occupiedMap);
                result.addSuccess();
            } catch (BizException e) {
                errors.add(new ImportError(row.getRowNum(), e.getMessage()));
            } catch (Exception e) {
                log.warn("导入第 {} 行失败", row.getRowNum(), e);
                errors.add(new ImportError(row.getRowNum(), "导入失败：" + e.getMessage()));
            }
        }
        return result;
    }

    /**
     * 动态解析 Excel 行：第 1 行必须为标准表头（按名称定位列），
     * 兼容只有 1 行表头的文件（如系统导出的文件）和模板（表头+说明行）。
     * 自动跳过说明行、模板示例行与全空行。
     *
     * @param file multipart 文件
     * @return 数据行列表（含 Excel 实际行号）
     */
    private List<DeviceImportRow> parseRows(MultipartFile file) {
        List<Map<Integer, String>> raw;
        try (InputStream in = file.getInputStream()) {
            // 不指定模型类，按行读取所有单元格（headRowNumber(0) 确保第 1 行表头也返回），自行按表头名称定位列
            raw = EasyExcel.read(in).headRowNumber(0).sheet().doReadSync();
        } catch (IOException e) {
            throw BizException.of(400, "文件读取失败：" + e.getMessage());
        }
        if (raw == null || raw.isEmpty()) {
            throw BizException.of(400, "文件内容为空");
        }

        // 第 1 行为表头：按名称定位列
        Map<Integer, String> headerRow = raw.get(0);
        Map<String, Integer> colIndex = new HashMap<>();
        if (headerRow != null) {
            headerRow.forEach((idx, name) -> {
                if (name != null && !name.trim().isEmpty()) {
                    colIndex.put(name.trim(), idx);
                }
            });
        }
        String[] requiredHeaders = {"所属机房名称", "所属区域", "机架名称", "上架单号", "占用位置", "设备类型", "设备名称"};
        for (String h : requiredHeaders) {
            if (!colIndex.containsKey(h)) {
                throw BizException.of(400, "表头缺少「" + h + "」，请使用系统提供的导入模板");
            }
        }

        List<DeviceImportRow> rows = new ArrayList<>();
        for (int i = 1; i < raw.size(); i++) {
            Map<Integer, String> cells = raw.get(i);
            DeviceImportRow row = new DeviceImportRow();
            row.setRoomName(cell(cells, colIndex, "所属机房名称"));
            row.setRegionName(cell(cells, colIndex, "所属区域"));
            row.setRackName(cell(cells, colIndex, "机架名称"));
            row.setApplyOrderNo(cell(cells, colIndex, "资源申请单"));
            row.setShelfOrderNo(cell(cells, colIndex, "上架单号"));
            row.setDept(cell(cells, colIndex, "部门"));
            row.setOccupyUnits(cell(cells, colIndex, "占用位置"));
            row.setDeviceType(cell(cells, colIndex, "设备类型"));
            row.setDeviceName(cell(cells, colIndex, "设备名称"));
            row.setBrand(cell(cells, colIndex, "设备品牌"));
            row.setModel(cell(cells, colIndex, "设备型号"));
            row.setRowNum(i + 1);

            // 跳过说明行（占用位置列以“说明”开头）、模板示例行（设备名称以“示例”开头）与全空行
            if (isNoteRow(row) || isExampleRow(row) || isBlankRow(row)) {
                continue;
            }
            rows.add(row);
        }
        return rows;
    }

    private String cell(Map<Integer, String> cells, Map<String, Integer> colIndex, String header) {
        Integer idx = colIndex.get(header);
        if (idx == null || cells == null) {
            return null;
        }
        String v = cells.get(idx);
        return v == null ? null : v.trim();
    }

    /** 说明行：占用位置列以“说明”开头 */
    private boolean isNoteRow(DeviceImportRow row) {
        return row.getOccupyUnits() != null && row.getOccupyUnits().startsWith("说明");
    }

    /** 模板示例行：设备名称以“示例”开头 */
    private boolean isExampleRow(DeviceImportRow row) {
        return row.getDeviceName() != null && row.getDeviceName().startsWith("示例");
    }

    /** 全空行 */
    private boolean isBlankRow(DeviceImportRow row) {
        return isEmpty(row.getRoomName()) && isEmpty(row.getRegionName()) && isEmpty(row.getRackName())
                && isEmpty(row.getShelfOrderNo()) && isEmpty(row.getOccupyUnits())
                && isEmpty(row.getDeviceType()) && isEmpty(row.getDeviceName());
    }

    private boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    /**
     * 单行进库：校验 -> 冲突检查 -> 入库 -> 更新内存机位表
     */
    private void importOneRow(DeviceImportRow row, Set<String> fileShelfNos,
                              Map<String, DcRoom> roomCache, Map<String, DcRegion> regionCache,
                              Map<String, DcRack> rackCache, Map<Long, Map<Integer, String>> occupiedMap) {
        // 1. 必填校验：机房/区域/机架/上架单号/占用位置/设备类型/设备名称
        String roomName = requireText(row.getRoomName(), "机房名称");
        String regionName = requireText(row.getRegionName(), "区域名称");
        String rackName = requireText(row.getRackName(), "机架名称");
        String shelfOrderNo = requireText(row.getShelfOrderNo(), "上架单号");
        String occupyUnits = requireText(row.getOccupyUnits(), "占用位置");
        String deviceType = requireText(row.getDeviceType(), "设备类型");
        String deviceName = requireText(row.getDeviceName(), "设备名称");

        // 2. 占用位置格式与范围校验放到查到机架后进行（按机架实际 U 位数）

        // 3. 上架单号在文件内不重复
        if (!fileShelfNos.add(shelfOrderNo)) {
            throw BizException.of(400, "上架单号已存在（文件内重复）");
        }

        // 4. 机房/区域/机架按名称 find-or-create，并校验级联归属
        DcRoom room = findOrCreateRoom(roomName, roomCache);
        DcRegion region = findOrCreateRegion(room, regionName, regionCache);
        DcRack rack = findOrCreateRack(region, rackName, rackCache);

        // 占用位置格式与范围校验（按机架实际 U 位数，默认 47）
        int maxUnit = rack.getTotalUnits() != null ? rack.getTotalUnits() : OccupyUtils.MAX_UNIT;
        List<Integer> units = OccupyUtils.parse(occupyUnits, maxUnit);

        // 5. 机位冲突校验：数据库 + 文件内部
        String ownerInfo = deviceName + "，上架单号 " + shelfOrderNo;
        Set<Integer> conflictUnits = new LinkedHashSet<>();
        Set<String> conflictOwners = new LinkedHashSet<>();
        // 5.1 与数据库已有设备冲突
        List<UnitConflictRow> dbConflicts = deviceUnitMapper.findConflicts(rack.getId(), units, null);
        for (UnitConflictRow c : dbConflicts) {
            conflictUnits.add(c.getUnitNo());
            conflictOwners.add(c.getDeviceName() + "，上架单号 " + c.getShelfOrderNo());
        }
        // 5.2 与文件内先前成功行冲突
        Map<Integer, String> rackOccupied = occupiedMap.getOrDefault(rack.getId(), new HashMap<>());
        for (Integer unit : units) {
            String owner = rackOccupied.get(unit);
            if (owner != null) {
                conflictUnits.add(unit);
                conflictOwners.add(owner);
            }
        }
        if (!conflictUnits.isEmpty()) {
            String slots = conflictUnits.stream().map(String::valueOf).collect(Collectors.joining("、"));
            String owners = String.join("；", conflictOwners);
            throw BizException.of(1001, "机位冲突：槽位 " + slots + " 已被设备【" + owners + "】占用");
        }

        // 6. 入库（内部会再次校验上架单号唯一性与机位冲突）
        row.setRoomId(room.getId());
        row.setRegionId(region.getId());
        row.setRackId(rack.getId());
        row.setShelfOrderNo(shelfOrderNo);
        row.setOccupyUnits(occupyUnits);
        row.setDeviceType(deviceType);
        row.setDeviceName(deviceName);
        deviceService.createDevice(row);

        // 7. 更新文件内部机位占用表
        for (Integer unit : units) {
            rackOccupied.put(unit, ownerInfo);
        }
        occupiedMap.put(rack.getId(), rackOccupied);
    }

    /** 按名称查找机房，不存在则创建 */
    private DcRoom findOrCreateRoom(String roomName, Map<String, DcRoom> cache) {
        return cache.computeIfAbsent(roomName, name -> {
            DcRoom room = roomMapper.selectOne(new QueryWrapper<DcRoom>().eq("room_name", name));
            if (room == null) {
                room = new DcRoom();
                room.setRoomName(name);
                room.setCreateTime(LocalDateTime.now());
                roomMapper.insert(room);
            }
            return room;
        });
    }

    /** 按名称查找区域（限指定机房下），不存在则创建；已存在但归属不一致则报错 */
    private DcRegion findOrCreateRegion(DcRoom room, String regionName, Map<String, DcRegion> cache) {
        return cache.computeIfAbsent(room.getRoomName() + "/" + regionName, key -> {
            DcRegion region = regionMapper.selectOne(new QueryWrapper<DcRegion>()
                    .eq("room_id", room.getId()).eq("region_name", regionName));
            if (region == null) {
                // 名称在其他机房下已存在时不允许串机房，直接报错提示
                Long otherRoomCount = regionMapper.selectCount(new QueryWrapper<DcRegion>()
                        .eq("region_name", regionName));
                if (otherRoomCount != null && otherRoomCount > 0) {
                    throw BizException.of(400, "区域【" + regionName + "】已存在于其他机房");
                }
                region = new DcRegion();
                region.setRoomId(room.getId());
                region.setRegionName(regionName);
                region.setCreateTime(LocalDateTime.now());
                regionMapper.insert(region);
            }
            return region;
        });
    }

    /** 按名称查找机架（限指定区域下），不存在则创建；已存在但归属不一致则报错 */
    private DcRack findOrCreateRack(DcRegion region, String rackName, Map<String, DcRack> cache) {
        return cache.computeIfAbsent(region.getRoomId() + "/" + region.getId() + "/" + rackName, key -> {
            DcRack rack = rackMapper.selectOne(new QueryWrapper<DcRack>()
                    .eq("region_id", region.getId()).eq("rack_name", rackName));
            if (rack == null) {
                Long otherRegionCount = rackMapper.selectCount(new QueryWrapper<DcRack>()
                        .eq("rack_name", rackName));
                if (otherRegionCount != null && otherRegionCount > 0) {
                    throw BizException.of(400, "机架【" + rackName + "】已存在于其他区域");
                }
                rack = new DcRack();
                rack.setRegionId(region.getId());
                rack.setRackName(rackName);
                rack.setTotalUnits(47);
                rack.setCreateTime(LocalDateTime.now());
                rackMapper.insert(rack);
            }
            return rack;
        });
    }

    /** 必填校验：取文本并校验非空 */
    private String requireText(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw BizException.of(400, fieldName + "不能为空");
        }
        return value.trim();
    }
}
