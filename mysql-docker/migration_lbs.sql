-- ============================================================
-- LBS 功能迁移脚本
-- 运行此脚本为现有 task 表添加地理位置字段
-- ============================================================

USE bounty_db;

-- 1. 添加地理位置字段到 task 表 (兼容旧版本 MySQL)
-- 先检查列是否存在，不存在则添加
SET @dbname = 'bounty_db';
SET @tablename = 'task';

-- 添加 latitude 列
SET @columnname = 'latitude';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
  'SELECT 1',
  CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' DECIMAL(10, 6) DEFAULT NULL COMMENT "纬度"')
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 添加 longitude 列
SET @columnname = 'longitude';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
  'SELECT 1',
  CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' DECIMAL(10, 6) DEFAULT NULL COMMENT "经度"')
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 添加 geo_hash 列
SET @columnname = 'geo_hash';
SET @preparedStatement = (SELECT IF(
  (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
   WHERE TABLE_SCHEMA = @dbname AND TABLE_NAME = @tablename AND COLUMN_NAME = @columnname) > 0,
  'SELECT 1',
  CONCAT('ALTER TABLE ', @tablename, ' ADD COLUMN ', @columnname, ' VARCHAR(12) DEFAULT NULL COMMENT "GeoHash编码"')
));
PREPARE alterIfNotExists FROM @preparedStatement;
EXECUTE alterIfNotExists;
DEALLOCATE PREPARE alterIfNotExists;

-- 2. 创建用户任务行为表（推荐系统用）
CREATE TABLE IF NOT EXISTS `user_task_behavior` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `behavior_type` VARCHAR(20) NOT NULL COMMENT '行为类型: VIEW, CLICK, FAVORITE, GRAB, COMPLETE',
    `category` VARCHAR(50) COMMENT '任务分类',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_task_id` (`task_id`),
    KEY `idx_behavior` (`user_id`, `behavior_type`),
    KEY `idx_category` (`user_id`, `category`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户任务行为表';

-- 3. 为现有测试任务添加模拟坐标（校园位置）
UPDATE `task` SET 
  latitude = 39.9970 + (RAND() * 0.01 - 0.005),
  longitude = 116.3270 + (RAND() * 0.01 - 0.005)
WHERE latitude IS NULL;

-- 4. 计算 GeoHash（简化版）
UPDATE `task` SET geo_hash = CONCAT('wx4g', SUBSTRING(MD5(CONCAT(latitude, longitude)), 1, 4))
WHERE geo_hash IS NULL AND latitude IS NOT NULL;

SELECT '✅ LBS 迁移脚本执行完成！' AS status;
