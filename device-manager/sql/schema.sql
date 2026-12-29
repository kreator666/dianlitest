-- =============================================================
-- 设备管理系统 数据库脚本（MySQL 5.7）
-- 数据库名：device_manager，字符集 utf8mb4
-- 使用方式：先手动创建数据库，再执行本脚本
--   CREATE DATABASE IF NOT EXISTS device_manager DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
--   USE device_manager;
--   SOURCE schema.sql;
-- =============================================================

-- ----------------------------
-- 系统用户表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `sys_user` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`    VARCHAR(64)  NOT NULL COMMENT '用户名',
  `password`    VARCHAR(128) NOT NULL COMMENT '密码（BCrypt 加密）',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统用户表';

-- ----------------------------
-- 机房表
-- ----------------------------
CREATE TABLE IF NOT EXISTS `dc_room` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `room_name`   VARCHAR(128) NOT NULL COMMENT '机房名称',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_room_name` (`room_name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '机房表';

-- ----------------------------
-- 区域表（机房下的二级区域）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `dc_region` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `room_id`     BIGINT      NOT NULL COMMENT '所属机房 ID',
  `region_name` VARCHAR(128) NOT NULL COMMENT '区域名称',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_room_region` (`room_id`, `region_name`),
  KEY `idx_region_room` (`room_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '区域表';

-- ----------------------------
-- 机架表（区域下的机柜，标准 47U）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `dc_rack` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `region_id`   BIGINT      NOT NULL COMMENT '所属区域 ID',
  `rack_name`   VARCHAR(128) NOT NULL COMMENT '机架名称',
  `total_units` TINYINT     NOT NULL DEFAULT 47 COMMENT '机架总 U 位数，默认 47',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_region_rack` (`region_id`, `rack_name`),
  KEY `idx_rack_region` (`region_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '机架表';

-- ----------------------------
-- 设备表（机房/区域/机架名称冗余存储）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `dc_device` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `room_id`         BIGINT       NOT NULL COMMENT '所属机房 ID',
  `room_name`       VARCHAR(128) NOT NULL COMMENT '所属机房名称（冗余）',
  `region_id`       BIGINT       NOT NULL COMMENT '所属区域 ID',
  `region_name`     VARCHAR(128) NOT NULL COMMENT '所属区域名称（冗余）',
  `rack_id`         BIGINT       NOT NULL COMMENT '所属机架 ID',
  `rack_name`       VARCHAR(128) NOT NULL COMMENT '所属机架名称（冗余）',
  `apply_order_no`  VARCHAR(64)  DEFAULT NULL COMMENT '资源申请单号',
  `shelf_order_no`  VARCHAR(64)  NOT NULL COMMENT '上架单号（唯一）',
  `dept`            VARCHAR(128) DEFAULT NULL COMMENT '使用部门',
  `occupy_units`    VARCHAR(128) NOT NULL COMMENT '占用位置，如 1-3,7,10',
  `device_type`     VARCHAR(64)  NOT NULL COMMENT '设备类型',
  `device_name`     VARCHAR(128) NOT NULL COMMENT '设备名称',
  `brand`           VARCHAR(64)  DEFAULT NULL COMMENT '设备品牌',
  `model`           VARCHAR(64)  DEFAULT NULL COMMENT '设备型号',
  `create_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_shelf_order_no` (`shelf_order_no`),
  KEY `idx_device_room` (`room_id`),
  KEY `idx_device_region` (`region_id`),
  KEY `idx_device_rack` (`rack_id`),
  KEY `idx_device_type` (`device_type`),
  KEY `idx_device_name` (`device_name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '设备表';

-- ----------------------------
-- 设备机位明细表（一行代表机架上的一个 U 位）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `dc_device_unit` (
  `id`        BIGINT  NOT NULL AUTO_INCREMENT COMMENT '主键',
  `device_id` BIGINT  NOT NULL COMMENT '所属设备 ID',
  `rack_id`   BIGINT  NOT NULL COMMENT '所属机架 ID',
  `unit_no`   TINYINT NOT NULL COMMENT 'U 位编号，范围 1~47',
  PRIMARY KEY (`id`),
  KEY `idx_rack_unit` (`rack_id`, `unit_no`),
  KEY `idx_unit_device` (`device_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '设备机位明细表';

-- ----------------------------
-- 设备元数据表（设备类型 + 品牌 + 型号 一条档案，三者联合唯一）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `dc_device_meta` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `device_type` VARCHAR(64)  NOT NULL COMMENT '设备类型',
  `brand`       VARCHAR(64)  NOT NULL COMMENT '品牌',
  `model`       VARCHAR(64)  NOT NULL COMMENT '型号',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_meta` (`device_type`, `brand`, `model`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '设备元数据表';

-- =============================================================
-- 示例数据（默认注释掉，需要时取消注释后执行）
-- 20 个机房示例：机房01 ~ 机房20
-- =============================================================
-- INSERT INTO `dc_room` (`room_name`) VALUES
-- ('机房01'), ('机房02'), ('机房03'), ('机房04'), ('机房05'),
-- ('机房06'), ('机房07'), ('机房08'), ('机房09'), ('机房10'),
-- ('机房11'), ('机房12'), ('机房13'), ('机房14'), ('机房15'),
-- ('机房16'), ('机房17'), ('机房18'), ('机房19'), ('机房20');
