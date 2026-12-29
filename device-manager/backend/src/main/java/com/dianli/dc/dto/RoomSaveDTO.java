package com.dianli.dc.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;

/**
 * 机房新增/编辑请求体
 */
@Data
public class RoomSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "机房名称不能为空")
    private String roomName;
}
