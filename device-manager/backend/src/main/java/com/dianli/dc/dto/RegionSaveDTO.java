package com.dianli.dc.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 区域新增/编辑请求体
 */
@Data
public class RegionSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "机房不能为空")
    private Long roomId;

    @NotBlank(message = "区域名称不能为空")
    private String regionName;
}
