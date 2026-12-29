package com.dianli.dc.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 机架新增/编辑请求体
 */
@Data
public class RackSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "区域不能为空")
    private Long regionId;

    @NotBlank(message = "机架名称不能为空")
    private String rackName;

    /** 总 U 位数，不传则默认 47 */
    private Integer totalUnits;
}
