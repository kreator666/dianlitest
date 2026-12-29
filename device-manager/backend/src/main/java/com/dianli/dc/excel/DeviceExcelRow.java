package com.dianli.dc.excel;

import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 设备导出/导入 Excel 行模型（中文表头）
 */
@Data
public class DeviceExcelRow implements Serializable {

    private static final long serialVersionUID = 1L;

    @ExcelProperty("所属机房名称")
    private String roomName;

    @ExcelProperty("所属区域")
    private String regionName;

    @ExcelProperty("机架名称")
    private String rackName;

    @ExcelProperty("资源申请单")
    private String applyOrderNo;

    @ExcelProperty("上架单号")
    private String shelfOrderNo;

    @ExcelProperty("部门")
    private String dept;

    @ExcelProperty("占用位置")
    private String occupyUnits;

    @ExcelProperty("设备类型")
    private String deviceType;

    @ExcelProperty("设备名称")
    private String deviceName;

    @ExcelProperty("设备品牌")
    private String brand;

    @ExcelProperty("设备型号")
    private String model;
}
