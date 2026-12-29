package com.dianli.dc.controller;

import com.alibaba.excel.EasyExcel;
import com.dianli.dc.common.PageResult;
import com.dianli.dc.common.Result;
import com.dianli.dc.dto.DeviceSaveDTO;
import com.dianli.dc.dto.ImportResult;
import com.dianli.dc.entity.DcDevice;
import com.dianli.dc.excel.DeviceExcelRow;
import com.dianli.dc.service.DeviceImportService;
import com.dianli.dc.service.DeviceService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 设备管理接口：分页查询、新增、编辑、删除、导出、导入模板、导入
 */
@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;
    private final DeviceImportService deviceImportService;

    /** 分页查询设备列表 */
    @GetMapping
    public Result<PageResult<DcDevice>> page(@RequestParam(defaultValue = "1") long pageNum,
                                             @RequestParam(defaultValue = "10") long pageSize,
                                             @RequestParam(required = false) Long roomId,
                                             @RequestParam(required = false) Long regionId,
                                             @RequestParam(required = false) Long rackId,
                                             @RequestParam(required = false) String deviceType,
                                             @RequestParam(required = false) String deviceName,
                                             @RequestParam(required = false) String brand,
                                             @RequestParam(required = false) String model,
                                             @RequestParam(required = false) String applyOrderNo,
                                             @RequestParam(required = false) String shelfOrderNo,
                                             @RequestParam(required = false) String dept) {
        return Result.success(deviceService.page(pageNum, pageSize, roomId, regionId, rackId, deviceType,
                deviceName, brand, model, applyOrderNo, shelfOrderNo, dept));
    }

    /** 新增设备 */
    @PostMapping
    public Result<Long> create(@Validated @RequestBody DeviceSaveDTO dto) {
        return Result.success(deviceService.createDevice(dto));
    }

    /** 编辑设备 */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Validated @RequestBody DeviceSaveDTO dto) {
        deviceService.updateDevice(id, dto);
        return Result.success();
    }

    /** 删除设备（同时删除机位明细） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        deviceService.deleteDevice(id);
        return Result.success();
    }

    /** 批量删除设备（同时删除机位明细） */
    @PostMapping("/batch-delete")
    public Result<Integer> batchDelete(@RequestBody List<Long> ids) {
        return Result.success(deviceService.deleteBatch(ids));
    }

    /** 导出设备列表 xlsx（查询条件与列表一致） */
    @GetMapping("/export")
    public void export(@RequestParam(required = false) Long roomId,
                       @RequestParam(required = false) Long regionId,
                       @RequestParam(required = false) Long rackId,
                       @RequestParam(required = false) String deviceType,
                       @RequestParam(required = false) String deviceName,
                       @RequestParam(required = false) String brand,
                       @RequestParam(required = false) String model,
                       @RequestParam(required = false) String applyOrderNo,
                       @RequestParam(required = false) String shelfOrderNo,
                       @RequestParam(required = false) String dept,
                       HttpServletResponse response) throws IOException {
        List<DcDevice> devices = deviceService.list(roomId, regionId, rackId, deviceType, deviceName,
                brand, model, applyOrderNo, shelfOrderNo, dept);
        List<DeviceExcelRow> rows = new ArrayList<>();
        for (DcDevice d : devices) {
            DeviceExcelRow row = new DeviceExcelRow();
            row.setRoomName(d.getRoomName());
            row.setRegionName(d.getRegionName());
            row.setRackName(d.getRackName());
            row.setApplyOrderNo(d.getApplyOrderNo());
            row.setShelfOrderNo(d.getShelfOrderNo());
            row.setDept(d.getDept());
            row.setOccupyUnits(d.getOccupyUnits());
            row.setDeviceType(d.getDeviceType());
            row.setDeviceName(d.getDeviceName());
            row.setBrand(d.getBrand());
            row.setModel(d.getModel());
            rows.add(row);
        }
        String filename = URLEncoder.encode("设备列表.xlsx", StandardCharsets.UTF_8.name()).replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + filename);
        EasyExcel.write(response.getOutputStream(), DeviceExcelRow.class)
                .sheet("设备列表")
                .doWrite(rows);
    }

    /** 下载导入模板 xlsx（含说明行与一行示例数据） */
    @GetMapping("/import-template")
    public void importTemplate(HttpServletResponse response) throws IOException {
        String filename = URLEncoder.encode("设备导入模板.xlsx", StandardCharsets.UTF_8.name()).replace("+", "%20");
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Content-Disposition", "attachment;filename=" + filename);

        // 表头
        List<List<String>> head = Arrays.asList(
                Arrays.asList("所属机房名称"), Arrays.asList("所属区域"), Arrays.asList("机架名称"),
                Arrays.asList("资源申请单"), Arrays.asList("上架单号"), Arrays.asList("部门"),
                Arrays.asList("占用位置"), Arrays.asList("设备类型"), Arrays.asList("设备名称"),
                Arrays.asList("设备品牌"), Arrays.asList("设备型号"));
        // 说明行：注明占用位置为单个数字（放置在“占用位置”列）
        List<String> noteRow = Arrays.asList("", "", "", "", "", "",
                "说明：占用位置填单个数字（1~该机架U数），一个设备只占用一个U位；批量录入多行即可，不允许填区间",
                "", "", "", "");
        // 示例数据行
        List<String> exampleRow = Arrays.asList("机房01", "A区", "A01", "APPLY-2026-0001", "SHELF-2026-0001",
                "信息部", "7", "服务器", "示例服务器", "华为", "2288H V5");

        List<List<String>> data = new ArrayList<>();
        data.add(noteRow);
        data.add(exampleRow);

        EasyExcel.write(response.getOutputStream())
                .head(head)
                .sheet("设备导入")
                .doWrite(data);
    }

    /** 导入设备 Excel：坏行收集错误不中断，好行入库 */
    @PostMapping("/import")
    public Result<ImportResult> importDevices(@RequestParam("file") MultipartFile file) {
        return Result.success(deviceImportService.importDevices(file));
    }
}
