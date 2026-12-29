package com.dianli.dc.mapper;

import lombok.Data;

import java.io.Serializable;

/**
 * 机位冲突查询结果行
 */
@Data
public class UnitConflictRow implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 被占用的 U 位 */
    private Integer unitNo;

    /** 占用该 U 位的设备 ID */
    private Long deviceId;

    /** 占用设备名称 */
    private String deviceName;

    /** 占用设备的上架单号 */
    private String shelfOrderNo;
}
