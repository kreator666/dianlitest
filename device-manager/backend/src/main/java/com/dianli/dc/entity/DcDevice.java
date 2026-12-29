package com.dianli.dc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 设备表：机房/区域/机架名称冗余存储，便于查询展示
 */
@Data
@TableName("dc_device")
public class DcDevice implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属机房 ID */
    private Long roomId;

    /** 所属机房名称（冗余） */
    private String roomName;

    /** 所属区域 ID */
    private Long regionId;

    /** 所属区域名称（冗余） */
    private String regionName;

    /** 所属机架 ID */
    private Long rackId;

    /** 所属机架名称（冗余） */
    private String rackName;

    /** 资源申请单号 */
    private String applyOrderNo;

    /** 上架单号，全局唯一 */
    private String shelfOrderNo;

    /** 使用部门 */
    private String dept;

    /** 占用位置，原样存储，单个数字，如 7 */
    private String occupyUnits;

    /** 设备类型 */
    private String deviceType;

    /** 设备名称 */
    private String deviceName;

    /** 设备品牌 */
    private String brand;

    /** 设备型号 */
    private String model;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;
}
