package com.dianli.dc.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

/**
 * 设备元数据保存请求：设备类型 + 品牌 + 型号 一条档案
 */
@Data
public class DeviceMetaSaveDTO {

    /** 设备类型 */
    @NotBlank(message = "设备类型不能为空")
    @Size(max = 64)
    private String deviceType;

    /** 品牌 */
    @NotBlank(message = "品牌不能为空")
    @Size(max = 64)
    private String brand;

    /** 型号 */
    @NotBlank(message = "型号不能为空")
    @Size(max = 64)
    private String model;
}
