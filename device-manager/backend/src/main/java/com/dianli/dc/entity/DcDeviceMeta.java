package com.dianli.dc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 设备元数据表：设备类型 + 品牌 + 型号 作为一个整体档案（三者联合唯一）
 */
@Data
@TableName("dc_device_meta")
public class DcDeviceMeta implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 设备类型，如 服务器 */
    private String deviceType;

    /** 品牌，如 华为 */
    private String brand;

    /** 型号，如 2288H V5 */
    private String model;

    /** 创建时间 */
    private LocalDateTime createTime;
}
