package com.dianli.dc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 机房表
 */
@Data
@TableName("dc_room")
public class DcRoom implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 机房名称，唯一 */
    private String roomName;

    /** 创建时间 */
    private LocalDateTime createTime;
}
