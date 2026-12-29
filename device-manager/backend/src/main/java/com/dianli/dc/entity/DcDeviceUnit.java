package com.dianli.dc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;

/**
 * 设备占用机位明细表：一行代表机架上的一个 U 位
 */
@Data
@TableName("dc_device_unit")
public class DcDeviceUnit implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属设备 ID */
    private Long deviceId;

    /** 所属机架 ID */
    private Long rackId;

    /** U 位编号，范围 1~47 */
    private Integer unitNo;
}
