package com.dianli.dc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 区域表（机房下的二级区域）
 */
@Data
@TableName("dc_region")
public class DcRegion implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属机房 ID */
    private Long roomId;

    /** 区域名称，同一机房下唯一 */
    private String regionName;

    /** 创建时间 */
    private LocalDateTime createTime;
}
