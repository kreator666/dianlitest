package com.dianli.dc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 机架表（区域下的机柜）
 */
@Data
@TableName("dc_rack")
public class DcRack implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属区域 ID */
    private Long regionId;

    /** 机架名称，同一区域下唯一 */
    private String rackName;

    /** 机架总 U 位数，默认 47 */
    private Integer totalUnits;

    /** 创建时间 */
    private LocalDateTime createTime;
}
