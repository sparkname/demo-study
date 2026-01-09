-- ============================================================
-- LBS 简化迁移脚本（直接运行）
-- ============================================================

USE bounty_db;

-- 1. 检查并添加列（如果报错"Duplicate column"可忽略）
ALTER TABLE `task` ADD COLUMN `latitude` DECIMAL(10, 6) DEFAULT NULL COMMENT '纬度';
ALTER TABLE `task` ADD COLUMN `longitude` DECIMAL(10, 6) DEFAULT NULL COMMENT '经度';
ALTER TABLE `task` ADD COLUMN `geo_hash` VARCHAR(12) DEFAULT NULL COMMENT 'GeoHash编码';

-- 2. 创建行为表
CREATE TABLE IF NOT EXISTS `user_task_behavior` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL,
    `task_id` BIGINT NOT NULL,
    `behavior_type` VARCHAR(20) NOT NULL,
    `category` VARCHAR(50),
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_task_id` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 3. 为现有任务添加测试坐标
UPDATE `task` SET 
  latitude = 39.9970 + (RAND() * 0.01 - 0.005),
  longitude = 116.3270 + (RAND() * 0.01 - 0.005)
WHERE latitude IS NULL;

UPDATE `task` SET geo_hash = CONCAT('wx4g', SUBSTRING(MD5(CONCAT(latitude, longitude)), 1, 4))
WHERE geo_hash IS NULL AND latitude IS NOT NULL;

SELECT '完成!' AS status;
