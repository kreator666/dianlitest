package com.dianli.dc.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.dianli.dc.common.BizException;
import com.dianli.dc.common.OccupyUtils;
import com.dianli.dc.common.PageResult;
import com.dianli.dc.dto.DeviceSaveDTO;
import com.dianli.dc.entity.DcDevice;
import com.dianli.dc.entity.DcDeviceUnit;
import com.dianli.dc.entity.DcRack;
import com.dianli.dc.entity.DcRegion;
import com.dianli.dc.entity.DcRoom;
import com.dianli.dc.mapper.DcDeviceMapper;
import com.dianli.dc.mapper.DcDeviceUnitMapper;
import com.dianli.dc.mapper.UnitConflictRow;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 设备服务：分页查询、新增/编辑、删除
 */
@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DcDeviceMapper deviceMapper;
    private final DcDeviceUnitMapper deviceUnitMapper;
    private final BaseDataService baseDataService;
    private final DeviceMetaService deviceMetaService;

    /**
     * 分页查询设备列表
     *
     * @param pageNum       页码，默认 1
     * @param pageSize      每页条数，默认 10
     * @param roomId        机房 ID
     * @param regionId      区域 ID
     * @param rackId        机架 ID
     * @param deviceType    设备类型（等值）
     * @param deviceName    设备名称（模糊）
     * @param brand         品牌（模糊）
     * @param model         型号（模糊）
     * @param applyOrderNo  资源申请单号（模糊）
     * @param shelfOrderNo  上架单号（模糊）
     * @param dept          部门（模糊）
     * @return 分页结果
     */
    public PageResult<DcDevice> page(long pageNum, long pageSize, Long roomId, Long regionId, Long rackId,
                                     String deviceType, String deviceName, String brand, String model,
                                     String applyOrderNo, String shelfOrderNo, String dept) {
        QueryWrapper<DcDevice> qw = buildQueryWrapper(roomId, regionId, rackId, deviceType, deviceName,
                brand, model, applyOrderNo, shelfOrderNo, dept);
        qw.orderByDesc("create_time").orderByDesc("id");
        Page<DcDevice> page = deviceMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        return new PageResult<>(page.getTotal(), page.getRecords());
    }

    /** 构建列表查询条件（列表/导出共用） */
    public QueryWrapper<DcDevice> buildQueryWrapper(Long roomId, Long regionId, Long rackId,
                                                    String deviceType, String deviceName, String brand,
                                                    String model, String applyOrderNo, String shelfOrderNo,
                                                    String dept) {
        QueryWrapper<DcDevice> qw = new QueryWrapper<>();
        if (roomId != null) {
            qw.eq("room_id", roomId);
        }
        if (regionId != null) {
            qw.eq("region_id", regionId);
        }
        if (rackId != null) {
            qw.eq("rack_id", rackId);
        }
        if (hasText(deviceType)) {
            qw.eq("device_type", deviceType.trim());
        }
        if (hasText(deviceName)) {
            qw.like("device_name", deviceName.trim());
        }
        if (hasText(brand)) {
            qw.like("brand", brand.trim());
        }
        if (hasText(model)) {
            qw.like("model", model.trim());
        }
        if (hasText(applyOrderNo)) {
            qw.like("apply_order_no", applyOrderNo.trim());
        }
        if (hasText(shelfOrderNo)) {
            qw.like("shelf_order_no", shelfOrderNo.trim());
        }
        if (hasText(dept)) {
            qw.like("dept", dept.trim());
        }
        return qw;
    }

    /**
     * 按查询条件查询全部记录（导出用）
     */
    public List<DcDevice> list(Long roomId, Long regionId, Long rackId, String deviceType, String deviceName,
                               String brand, String model, String applyOrderNo, String shelfOrderNo, String dept) {
        return deviceMapper.selectList(buildQueryWrapper(roomId, regionId, rackId, deviceType, deviceName,
                brand, model, applyOrderNo, shelfOrderNo, dept)
                .orderByDesc("create_time").orderByDesc("id"));
    }

    /**
     * 新增设备（含机位明细与字典自动写入）
     *
     * @param dto 保存请求
     * @return 设备 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public Long createDevice(DeviceSaveDTO dto) {
        DcDevice device = doSave(dto, null);
        return device.getId();
    }

    /**
     * 编辑设备
     *
     * @param id  设备 ID
     * @param dto 保存请求
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateDevice(Long id, DeviceSaveDTO dto) {
        if (deviceMapper.selectById(id) == null) {
            throw BizException.of(400, "设备不存在");
        }
        doSave(dto, id);
    }

    /**
     * 新增/编辑共用的保存流程：
     * 1. 校验 room/region/rack 存在且级联归属正确
     * 2. 上架单号唯一性（编辑时排除自身）
     * 3. 解析占用位置
     * 4. 机位冲突校验
     * 5. 写 dc_device，先删后插 dc_device_unit 明细
     * 6. occupyUnits 原样存储，机房/区域/机架名称冗余存储
     * 7. 设备类型/品牌/型号自动 upsert 进字典
     *
     * @param dto        保存请求
     * @param deviceId   编辑时的设备 ID，新增为 null
     * @return 保存后的设备
     */
    private DcDevice doSave(DeviceSaveDTO dto, Long deviceId) {
        // 1. 校验 room/region/rack 存在且级联归属正确
        DcRoom room = baseDataService.requireRoom(dto.getRoomId());
        DcRegion region = baseDataService.requireRegion(dto.getRegionId());
        DcRack rack = baseDataService.requireRack(dto.getRackId());
        if (!region.getRoomId().equals(room.getId())) {
            throw BizException.of(400, "区域不属于该机房");
        }
        if (!rack.getRegionId().equals(region.getId())) {
            throw BizException.of(400, "机架不属于该区域");
        }

        // 2. 上架单号唯一性（编辑时排除自身）
        QueryWrapper<DcDevice> shelfQw = new QueryWrapper<DcDevice>().eq("shelf_order_no", dto.getShelfOrderNo());
        if (deviceId != null) {
            shelfQw.ne("id", deviceId);
        }
        if (deviceMapper.selectCount(shelfQw) > 0) {
            throw BizException.of(400, "上架单号已存在");
        }

        // 3. 解析占用位置（按机架实际 U 位数校验，默认 47）
        int maxUnit = rack.getTotalUnits() != null ? rack.getTotalUnits() : OccupyUtils.MAX_UNIT;
        List<Integer> units = OccupyUtils.parse(dto.getOccupyUnits(), maxUnit);

        // 4. 机位冲突校验
        List<UnitConflictRow> conflicts = deviceUnitMapper.findConflicts(rack.getId(), units, deviceId);
        if (!conflicts.isEmpty()) {
            String slots = conflicts.stream().map(c -> String.valueOf(c.getUnitNo()))
                    .distinct().collect(Collectors.joining("、"));
            UnitConflictRow first = conflicts.get(0);
            throw BizException.of(1001,
                    "机位冲突：槽位 " + slots + " 已被设备【" + first.getDeviceName()
                            + "，上架单号 " + first.getShelfOrderNo() + "】占用");
        }

        // 5-6. 写 dc_device（occupyUnits 原样存储，名称冗余存储）
        DcDevice device;
        if (deviceId == null) {
            device = new DcDevice();
            device.setCreateTime(LocalDateTime.now());
        } else {
            device = deviceMapper.selectById(deviceId);
        }
        device.setRoomId(room.getId());
        device.setRoomName(room.getRoomName());
        device.setRegionId(region.getId());
        device.setRegionName(region.getRegionName());
        device.setRackId(rack.getId());
        device.setRackName(rack.getRackName());
        device.setApplyOrderNo(trimToNull(dto.getApplyOrderNo()));
        device.setShelfOrderNo(dto.getShelfOrderNo());
        device.setDept(trimToNull(dto.getDept()));
        device.setOccupyUnits(dto.getOccupyUnits());
        device.setDeviceType(dto.getDeviceType());
        device.setDeviceName(dto.getDeviceName());
        device.setBrand(trimToNull(dto.getBrand()));
        device.setModel(trimToNull(dto.getModel()));
        device.setUpdateTime(LocalDateTime.now());
        if (deviceId == null) {
            deviceMapper.insert(device);
        } else {
            deviceMapper.updateById(device);
            // 先删后插该机位的 dc_device_unit 明细
            deviceUnitMapper.delete(new QueryWrapper<DcDeviceUnit>().eq("device_id", device.getId()));
        }

        // 写入机位明细
        List<DcDeviceUnit> unitList = new ArrayList<>();
        for (Integer unitNo : units) {
            DcDeviceUnit unit = new DcDeviceUnit();
            unit.setDeviceId(device.getId());
            unit.setRackId(rack.getId());
            unit.setUnitNo(unitNo);
            unitList.add(unit);
        }
        for (DcDeviceUnit unit : unitList) {
            deviceUnitMapper.insert(unit);
        }

        // 7. 设备类型/品牌/型号组合自动沉淀为设备元数据档案（不抛错）
        deviceMetaService.upsertQuietly(dto.getDeviceType(), dto.getBrand(), dto.getModel());

        return device;
    }

    /**
     * 删除设备（同时删除机位明细）
     *
     * @param id 设备 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteDevice(Long id) {
        if (deviceMapper.selectById(id) == null) {
            throw BizException.of(400, "设备不存在");
        }
        deviceUnitMapper.delete(new QueryWrapper<DcDeviceUnit>().eq("device_id", id));
        deviceMapper.deleteById(id);
    }

    /**
     * 批量删除设备（同时删除机位明细）
     *
     * @param ids 设备 ID 列表
     * @return 实际删除条数
     */
    @Transactional(rollbackFor = Exception.class)
    public int deleteBatch(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw BizException.of(400, "请选择要删除的设备");
        }
        deviceUnitMapper.delete(new QueryWrapper<DcDeviceUnit>().in("device_id", ids));
        return deviceMapper.deleteBatchIds(ids);
    }

    private boolean hasText(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private String trimToNull(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        }
        return s.trim();
    }
}
