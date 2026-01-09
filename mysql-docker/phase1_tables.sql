-- ============================================================
-- 阶段1 新增表 - 运行此脚本添加新功能所需的表
-- ============================================================

USE bounty_db;

-- 1. 任务评论表（支持多层嵌套回复）
DROP TABLE IF EXISTS `task_comment`;
CREATE TABLE `task_comment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '评论ID',
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `user_id` BIGINT NOT NULL COMMENT '评论者ID',
    `content` VARCHAR(500) NOT NULL COMMENT '评论内容',
    `parent_id` BIGINT DEFAULT NULL COMMENT '父评论ID(用于多层嵌套回复)',
    `root_id` BIGINT DEFAULT NULL COMMENT '根评论ID(便于查询整棵评论树)',
    `depth` INT DEFAULT 0 COMMENT '嵌套深度(0=顶级评论)',
    `reply_to_user_id` BIGINT DEFAULT NULL COMMENT '回复目标用户ID',
    `like_count` INT DEFAULT 0 COMMENT '点赞数',
    `status` INT DEFAULT 1 COMMENT '状态: 0-已删除, 1-正常',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_task_id` (`task_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_parent_id` (`parent_id`),
    KEY `idx_root_id` (`root_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务评论表';

-- 插入测试评论数据
INSERT INTO `task_comment` (`task_id`, `user_id`, `content`, `parent_id`, `root_id`, `depth`, `reply_to_user_id`) VALUES
(1, 2, '这个任务看起来不错，取快递方便吗？', NULL, NULL, 0, NULL),
(1, 1, '在学校南门的菜鸟驿站，很方便的！', 1, 1, 1, 2),
(1, 3, '我也想问问，几点去取比较好？', 1, 1, 1, 2),
(1, 2, '下午5点前都可以的', 3, 1, 2, 3),
(2, 3, '打印店在图书馆几楼？', NULL, NULL, 0, NULL);

-- 2. 用户收藏表
DROP TABLE IF EXISTS `user_favorite`;
CREATE TABLE `user_favorite` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_task` (`user_id`, `task_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_task_id` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户收藏表';

-- 插入测试收藏数据
INSERT INTO `user_favorite` (`user_id`, `task_id`) VALUES
(1, 3), (1, 4),
(2, 1), (2, 4),
(3, 1), (3, 2);

-- 3. 举报记录表
DROP TABLE IF EXISTS `report`;
CREATE TABLE `report` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `reporter_id` BIGINT NOT NULL COMMENT '举报人ID',
    `target_type` VARCHAR(20) NOT NULL COMMENT '举报类型: TASK, USER',
    `target_id` BIGINT NOT NULL COMMENT '目标ID',
    `reason` VARCHAR(50) NOT NULL COMMENT '举报原因分类',
    `description` VARCHAR(500) COMMENT '详细描述',
    `status` INT DEFAULT 0 COMMENT '状态: 0-待处理, 1-已处理, 2-已驳回',
    `handle_result` VARCHAR(500) COMMENT '处理结果',
    `handler_id` BIGINT COMMENT '处理人ID',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `handle_time` DATETIME COMMENT '处理时间',
    PRIMARY KEY (`id`),
    KEY `idx_reporter` (`reporter_id`),
    KEY `idx_target` (`target_type`, `target_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='举报记录表';

SELECT '✅ 阶段1新增表创建完成！' AS result;
