-- =====================================================
-- 消息去重表和任务状态日志表 - 独立初始化脚本
-- 版本: 2.0
-- 使用场景：
-- 1. 抢单消息消费去重
-- 2. 任务状态变更追踪
-- 3. 其他需要幂等性保障的消息消费场景
-- =====================================================

USE bounty_db;

-- =====================================================
-- 消息去重表（用于幂等性保障）
-- =====================================================
DROP TABLE IF EXISTS `message_consume_record`;
CREATE TABLE `message_consume_record` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `message_id` VARCHAR(128) NOT NULL COMMENT '消息唯一ID',
    `topic` VARCHAR(64) NOT NULL COMMENT '消息主题',
    `consumer_group` VARCHAR(64) NOT NULL COMMENT '消费者组',
    `consume_status` TINYINT NOT NULL DEFAULT 1 COMMENT '消费状态：1-成功，0-失败',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次消费时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_message_id_topic_group` (`message_id`, `topic`, `consumer_group`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息消费去重记录表';

-- =====================================================
-- 任务状态变更记录表（用于业务审计和问题追踪）
-- =====================================================
DROP TABLE IF EXISTS `task_status_log`;
CREATE TABLE `task_status_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `from_status` TINYINT COMMENT '原状态',
    `to_status` TINYINT NOT NULL COMMENT '新状态',
    `operator_id` BIGINT COMMENT '操作人ID',
    `operator_type` VARCHAR(20) COMMENT '操作人类型：PUBLISHER-发布者，HUNTER-猎人，SYSTEM-系统',
    `remark` VARCHAR(500) COMMENT '备注',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_task_id` (`task_id`),
    KEY `idx_create_time` (`create_time`),
    KEY `idx_operator` (`operator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务状态变更日志表';

-- 插入测试状态变更记录
INSERT INTO `task_status_log` (`task_id`, `from_status`, `to_status`, `operator_id`, `operator_type`, `remark`) VALUES
(1, NULL, 0, 1, 'PUBLISHER', '任务发布'),
(2, NULL, 0, 1, 'PUBLISHER', '任务发布'),
(3, NULL, 0, 2, 'PUBLISHER', '任务发布'),
(4, NULL, 0, 3, 'PUBLISHER', '任务发布'),
(5, NULL, 0, 1, 'PUBLISHER', '任务发布'),
(5, 0, 1, 2, 'HUNTER', '任务被接单');

SELECT '✅ 幂等性和状态日志表初始化完成！' AS status;

