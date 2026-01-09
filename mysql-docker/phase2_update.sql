-- Phase 2 Database Updates
USE bounty_db;

-- 1. 更新 user 表结构
-- 添加邀请码相关字段
SET @exist := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='bounty_db' AND table_name='user' AND column_name='invite_code');
SET @sql := IF(@exist=0, 'ALTER TABLE user ADD COLUMN invite_code VARCHAR(10) DEFAULT NULL COMMENT "我的邀请码" UNIQUE', 'SELECT "invite_code exists"');
PREPARE stmt FROM @sql;
EXECUTE stmt;

SET @exist := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='bounty_db' AND table_name='user' AND column_name='invited_by');
SET @sql := IF(@exist=0, 'ALTER TABLE user ADD COLUMN invited_by BIGINT DEFAULT NULL COMMENT "邀请人ID"', 'SELECT "invited_by exists"');
PREPARE stmt FROM @sql;
EXECUTE stmt;

SET @exist := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='bounty_db' AND table_name='user' AND column_name='invite_count');
SET @sql := IF(@exist=0, 'ALTER TABLE user ADD COLUMN invite_count INT DEFAULT 0 COMMENT "已邀请人数"', 'SELECT "invite_count exists"');
PREPARE stmt FROM @sql;
EXECUTE stmt;

-- 添加索引
SET @exist := (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema='bounty_db' AND table_name='user' AND index_name='idx_invited_by');
SET @sql := IF(@exist=0, 'CREATE INDEX idx_invited_by ON user(invited_by)', 'SELECT "idx_invited_by exists"');
PREPARE stmt FROM @sql;
EXECUTE stmt;


-- 2. 创建邀请奖励记录表
CREATE TABLE IF NOT EXISTS `invite_reward` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `inviter_id` BIGINT NOT NULL COMMENT '邀请人ID',
    `invitee_id` BIGINT NOT NULL COMMENT '被邀请人ID',
    `reward_amount` DECIMAL(10,2) NOT NULL DEFAULT 5.00 COMMENT '奖励金额',
    `status` INT DEFAULT 0 COMMENT '状态: 0-待发放, 1-已发放, 2-已失效',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `issue_time` DATETIME COMMENT '发放时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_invitee` (`invitee_id`),
    KEY `idx_inviter` (`inviter_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='邀请奖励记录表';


-- 3. 创建信用分变更记录表
CREATE TABLE IF NOT EXISTS `credit_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `delta` INT NOT NULL COMMENT '变化值(正/负)',
    `score_before` INT NOT NULL COMMENT '变更前分数',
    `score_after` INT NOT NULL COMMENT '变更后分数',
    `reason` VARCHAR(100) NOT NULL COMMENT '变化原因',
    `related_type` VARCHAR(20) COMMENT '关联类型: TASK, REVIEW, REPORT',
    `related_id` BIGINT COMMENT '关联ID',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信用分变更记录表';

SELECT 'Phase 2 Database Update Completed' as status;
