package com.dianli.dc.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 设备新增/编辑请求体
 */
@Data
public class DeviceSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "机房不能为空")
    private Long roomId;

    @NotNull(message = "区域不能为空")
    private Long regionId;

    @NotNull(message = "机架不能为空")
    private Long rackId;

    /** 资源申请单号 */
    private String applyOrderNo;

    @NotBlank(message = "上架单号不能为空")
    private String shelfOrderNo;

    /** 使用部门 */
    private String dept;

    /** 占用位置，单个数字，如 7 */
    @NotBlank(message = "占用位置不能为空")
    private String occupyUnits;

    @NotBlank(message = "设备类型不能为空")
    private String deviceType;

    @NotBlank(message = "设备名称不能为空")
    private String deviceName;

    /** 设备品牌 */
    private String brand;

    /** 设备型号 */
    private String model;
}
