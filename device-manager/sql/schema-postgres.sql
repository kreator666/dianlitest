-- =============================================================
-- 设备管理系统 数据库脚本（PostgreSQL）
-- 数据库名：device_manager
-- 使用方式：
--   CREATE DATABASE device_manager;
--   psql -U postgres -d device_manager -f schema-postgres.sql
-- =============================================================

-- ----------------------------
-- 系统用户表
-- ----------------------------
CREATE TABLE IF NOT EXISTS sys_user (
  id          BIGSERIAL    PRIMARY KEY,
  username    VARCHAR(64)  NOT NULL,
  password    VARCHAR(128) NOT NULL,
  create_time TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
COMMENT ON TABLE  sys_user            IS '系统用户表';
COMMENT ON COLUMN sys_user.username   IS '用户名';
COMMENT ON COLUMN sys_user.password   IS '密码（BCrypt 加密）';

CREATE UNIQUE INDEX IF NOT EXISTS uk_username ON sys_user (username);

-- ----------------------------
-- 机房表
-- ----------------------------
CREATE TABLE IF NOT EXISTS dc_room (
  id          BIGSERIAL    PRIMARY KEY,
  room_name   VARCHAR(128) NOT NULL,
  create_time TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
COMMENT ON TABLE dc_room IS '机房表';
CREATE UNIQUE INDEX IF NOT EXISTS uk_room_name ON dc_room (room_name);

-- ----------------------------
-- 区域表（机房下的二级区域）
-- ----------------------------
CREATE TABLE IF NOT EXISTS dc_region (
  id          BIGSERIAL    PRIMARY KEY,
  room_id     BIGINT       NOT NULL,
  region_name VARCHAR(128) NOT NULL,
  create_time TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
COMMENT ON TABLE dc_region IS '区域表';
COMMENT ON COLUMN dc_region.room_id IS '所属机房 ID';
CREATE UNIQUE INDEX IF NOT EXISTS uk_room_region ON dc_region (room_id, region_name);
CREATE INDEX IF NOT EXISTS idx_region_room ON dc_region (room_id);

-- ----------------------------
-- 机架表（区域下的机柜，标准 47U）
-- ----------------------------
CREATE TABLE IF NOT EXISTS dc_rack (
  id          BIGSERIAL    PRIMARY KEY,
  region_id   BIGINT       NOT NULL,
  rack_name   VARCHAR(128) NOT NULL,
  total_units SMALLINT     NOT NULL DEFAULT 47,
  create_time TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
COMMENT ON TABLE dc_rack IS '机架表';
COMMENT ON COLUMN dc_rack.region_id   IS '所属区域 ID';
COMMENT ON COLUMN dc_rack.total_units IS '机架总 U 位数，默认 47';
CREATE UNIQUE INDEX IF NOT EXISTS uk_region_rack ON dc_rack (region_id, rack_name);
CREATE INDEX IF NOT EXISTS idx_rack_region ON dc_rack (region_id);

-- ----------------------------
-- 设备表（机房/区域/机架名称冗余存储）
-- ----------------------------
CREATE TABLE IF NOT EXISTS dc_device (
  id             BIGSERIAL    PRIMARY KEY,
  room_id        BIGINT       NOT NULL,
  room_name      VARCHAR(128) NOT NULL,
  region_id      BIGINT       NOT NULL,
  region_name    VARCHAR(128) NOT NULL,
  rack_id        BIGINT       NOT NULL,
  rack_name      VARCHAR(128) NOT NULL,
  apply_order_no VARCHAR(64),
  shelf_order_no VARCHAR(64)  NOT NULL,
  dept           VARCHAR(128),
  occupy_units   VARCHAR(128) NOT NULL,
  device_type    VARCHAR(64)  NOT NULL,
  device_name    VARCHAR(128) NOT NULL,
  brand          VARCHAR(64),
  model          VARCHAR(64),
  create_time    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
COMMENT ON TABLE dc_device IS '设备表';
COMMENT ON COLUMN dc_device.room_name      IS '所属机房名称（冗余）';
COMMENT ON COLUMN dc_device.region_name    IS '所属区域名称（冗余）';
COMMENT ON COLUMN dc_device.rack_name      IS '所属机架名称（冗余）';
COMMENT ON COLUMN dc_device.apply_order_no IS '资源申请单号';
COMMENT ON COLUMN dc_device.shelf_order_no IS '上架单号（唯一）';
COMMENT ON COLUMN dc_device.dept           IS '使用部门';
COMMENT ON COLUMN dc_device.occupy_units   IS '占用位置，如 1-3,7,10';
CREATE UNIQUE INDEX IF NOT EXISTS uk_shelf_order_no ON dc_device (shelf_order_no);
CREATE INDEX IF NOT EXISTS idx_device_room   ON dc_device (room_id);
CREATE INDEX IF NOT EXISTS idx_device_region ON dc_device (region_id);
CREATE INDEX IF NOT EXISTS idx_device_rack   ON dc_device (rack_id);
CREATE INDEX IF NOT EXISTS idx_device_type   ON dc_device (device_type);
CREATE INDEX IF NOT EXISTS idx_device_name   ON dc_device (device_name);

-- ----------------------------
-- 设备机位明细表（一行代表机架上的一个 U 位）
-- ----------------------------
CREATE TABLE IF NOT EXISTS dc_device_unit (
  id        BIGSERIAL PRIMARY KEY,
  device_id BIGINT  NOT NULL,
  rack_id   BIGINT  NOT NULL,
  unit_no   SMALLINT NOT NULL
);
COMMENT ON TABLE dc_device_unit IS '设备机位明细表';
COMMENT ON COLUMN dc_device_unit.unit_no IS 'U 位编号，范围 1~47';
CREATE INDEX IF NOT EXISTS idx_rack_unit    ON dc_device_unit (rack_id, unit_no);
CREATE INDEX IF NOT EXISTS idx_unit_device  ON dc_device_unit (device_id);

-- ----------------------------
-- 设备元数据表（设备类型 + 品牌 + 型号 一条档案，三者联合唯一）
-- ----------------------------
CREATE TABLE IF NOT EXISTS dc_device_meta (
  id          BIGSERIAL   PRIMARY KEY,
  device_type VARCHAR(64) NOT NULL,
  brand       VARCHAR(64) NOT NULL,
  model       VARCHAR(64) NOT NULL,
  create_time TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);
COMMENT ON TABLE dc_device_meta IS '设备元数据表：设备类型+品牌+型号 一条档案';
COMMENT ON COLUMN dc_device_meta.device_type IS '设备类型';
COMMENT ON COLUMN dc_device_meta.brand IS '品牌';
COMMENT ON COLUMN dc_device_meta.model IS '型号';
CREATE UNIQUE INDEX IF NOT EXISTS uk_meta ON dc_device_meta (device_type, brand, model);

-- ----------------------------
-- update_time 自动更新触发器（模拟 MySQL ON UPDATE CURRENT_TIMESTAMP）
-- ----------------------------
CREATE OR REPLACE FUNCTION touch_update_time() RETURNS trigger AS $$
BEGIN
  NEW.update_time := CURRENT_TIMESTAMP;
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_device_update_time ON dc_device;
CREATE TRIGGER trg_device_update_time BEFORE UPDATE ON dc_device
  FOR EACH ROW EXECUTE FUNCTION touch_update_time();

-- =============================================================
-- 示例数据（默认注释掉，需要时取消注释后执行）
-- 20 个机房示例：机房01 ~ 机房20
-- =============================================================
-- INSERT INTO dc_room (room_name) VALUES
-- ('机房01'), ('机房02'), ('机房03'), ('机房04'), ('机房05'),
-- ('机房06'), ('机房07'), ('机房08'), ('机房09'), ('机房10'),
-- ('机房11'), ('机房12'), ('机房13'), ('机房14'), ('机房15'),
-- ('机房16'), ('机房17'), ('机房18'), ('机房19'), ('机房20');
