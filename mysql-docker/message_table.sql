-- ============================================================
-- 消息通知表 - 独立初始化脚本
-- 版本: 2.0
-- ============================================================

USE bounty_db;

-- 消息通知表
DROP TABLE IF EXISTS `message`;
CREATE TABLE `message` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    `user_id` BIGINT NOT NULL COMMENT '接收消息的用户ID',
    `type` VARCHAR(50) NOT NULL COMMENT '消息类型: TASK_GRABBED, TASK_SUBMITTED, TASK_COMPLETED, TASK_PUBLISHED, SYSTEM',
    `title` VARCHAR(200) NOT NULL COMMENT '消息标题',
    `content` TEXT COMMENT '消息内容',
    `related_id` BIGINT COMMENT '关联ID（如任务ID）',
    `is_read` TINYINT(1) DEFAULT 0 COMMENT '是否已读: 0-未读, 1-已读',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `read_time` DATETIME COMMENT '已读时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_is_read` (`is_read`),
    KEY `idx_type` (`type`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息通知表';

-- 插入测试消息
INSERT INTO `message` (`user_id`, `type`, `title`, `content`, `related_id`, `is_read`) VALUES
(1, 'SYSTEM', '欢迎使用Uni-Bounty', '感谢您使用校园众包平台，开启您的赚钱之旅！', NULL, 0),
(1, 'TASK_PUBLISHED', '任务发布成功', '您的任务"帮我取快递"已成功发布，等待接单中...', 1, 1),
(1, 'TASK_GRABBED', '您的任务已被接单', '您发布的任务"代领快递"已被张三接单，请及时联系。', 5, 0),
(2, 'SYSTEM', '欢迎使用Uni-Bounty', '感谢您使用校园众包平台，开启您的赚钱之旅！', NULL, 0),
(2, 'TASK_PUBLISHED', '任务发布成功', '您的任务"帮忙带饭"已成功发布，等待接单中...', 3, 0),
(3, 'SYSTEM', '欢迎使用Uni-Bounty', '感谢您使用校园众包平台，开启您的赚钱之旅！', NULL, 0),
(4, 'SYSTEM', '欢迎使用Uni-Bounty', '感谢您使用校园众包平台，开启您的赚钱之旅！', NULL, 0);

-- 私聊消息表
DROP TABLE IF EXISTS `private_message`;
CREATE TABLE `private_message` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `from_user_id` BIGINT NOT NULL COMMENT '发送者ID',
    `to_user_id` BIGINT NOT NULL COMMENT '接收者ID',
    `content` TEXT NOT NULL COMMENT '消息内容',
    `task_id` BIGINT COMMENT '关联任务ID',
    `is_read` TINYINT(1) DEFAULT 0 COMMENT '是否已读',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `read_time` DATETIME COMMENT '已读时间',
    PRIMARY KEY (`id`),
    KEY `idx_from_user` (`from_user_id`),
    KEY `idx_to_user` (`to_user_id`),
    KEY `idx_task` (`task_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='私聊消息表';

-- 插入测试私聊消息
INSERT INTO `private_message` (`from_user_id`, `to_user_id`, `content`, `task_id`, `is_read`) VALUES
(2, 1, '你好，我可以帮你取快递', 1, 1),
(1, 2, '好的，谢谢！请尽快送到3号楼下', 1, 0),
(3, 2, '关于带饭的任务，我想接单', 3, 0);

SELECT '✅ 消息表初始化完成！' AS status;
