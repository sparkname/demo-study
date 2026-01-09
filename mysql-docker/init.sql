-- ============================================================
-- Uni-Bounty 校园众包系统 - 数据库初始化脚本
-- 版本: 2.0
-- 更新日期: 2025-12-24
-- ============================================================

-- 1. 创建数据库
CREATE DATABASE IF NOT EXISTS bounty_db DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 2. 进入数据库
USE bounty_db;

-- ============================================================
-- 用户表 (bounty-user 服务)
-- ============================================================
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `username` VARCHAR(50) NOT NULL COMMENT '学号/用户名',
    `password` VARCHAR(100) NOT NULL COMMENT '密码',
    `nickname` VARCHAR(50) DEFAULT NULL COMMENT '昵称',
    `phone` VARCHAR(20) DEFAULT NULL COMMENT '手机号',
    `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
    `role` VARCHAR(20) DEFAULT 'STUDENT' COMMENT '角色: STUDENT(学生), ADMIN(管理员)',
    `balance` DECIMAL(10, 2) DEFAULT 0.00 COMMENT '账户余额',
    `frozen_balance` DECIMAL(10, 2) DEFAULT 0.00 COMMENT '冻结余额(发布任务时托管)',
    `reputation_score` INT DEFAULT 100 COMMENT '信誉分(0-100)',
    `invite_code` VARCHAR(10) DEFAULT NULL COMMENT '我的邀请码',
    `invited_by` BIGINT DEFAULT NULL COMMENT '邀请人ID',
    `invite_count` INT DEFAULT 0 COMMENT '已邀请人数',
    `status` INT DEFAULT 1 COMMENT '状态: 0-禁用, 1-正常',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    UNIQUE KEY `uk_invite_code` (`invite_code`),
    KEY `idx_status` (`status`),
    KEY `idx_create_time` (`create_time`),
    KEY `idx_invited_by` (`invited_by`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 初始化测试用户
INSERT INTO `user` (`username`, `password`, `nickname`, `role`, `balance`, `reputation_score`, `phone`, `avatar`) VALUES
('2021001', '123456', '张三', 'STUDENT', 500.00, 100, '13800138001', NULL),
('2021002', '123456', '李四', 'STUDENT', 300.00, 95, '13800138002', NULL),
('2021003', '123456', '王五', 'STUDENT', 1000.00, 100, '13800138003', NULL),
('2021004', '123456', '赵六', 'STUDENT', 200.00, 98, '13800138004', NULL),
('admin', 'admin123', '管理员', 'ADMIN', 0.00, 100, '13800000000', NULL);

-- ============================================================
-- 任务表 (bounty-task 服务)
-- ============================================================
DROP TABLE IF EXISTS `task`;
CREATE TABLE `task` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `publisher_id` BIGINT NOT NULL COMMENT '发布者ID',
    `hunter_id` BIGINT DEFAULT NULL COMMENT '接单者ID(猎人)',
    `title` VARCHAR(100) NOT NULL COMMENT '任务标题',
    `description` TEXT COMMENT '任务描述',
    `category` VARCHAR(50) DEFAULT 'OTHER' COMMENT '分类: DELIVERY(代取快递), ERRAND(代跑腿), PRINT(代打印), TUTOR(代辅导), OTHER(其他)',
    `bounty` DECIMAL(10, 2) NOT NULL COMMENT '赏金',
    `status` INT DEFAULT 0 COMMENT '状态: 0-待抢, 1-进行中, 2-待验收, 3-已完成, 4-已取消, -1-已关闭',
    `deadline` DATETIME COMMENT '截止时间',
    `location` VARCHAR(255) COMMENT '任务地点',
    `image_url` VARCHAR(500) COMMENT '任务附图URL(多图用逗号分隔)',
    `contact_info` VARCHAR(100) COMMENT '联系方式',
    `remark` TEXT COMMENT '备注',
    `latitude` DECIMAL(10, 6) DEFAULT NULL COMMENT '纬度',
    `longitude` DECIMAL(10, 6) DEFAULT NULL COMMENT '经度',
    `geo_hash` VARCHAR(12) DEFAULT NULL COMMENT 'GeoHash编码(用于快速检索)',
    `grab_time` DATETIME DEFAULT NULL COMMENT '抢单时间',
    `complete_time` DATETIME DEFAULT NULL COMMENT '完成时间',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_publisher` (`publisher_id`),
    KEY `idx_hunter` (`hunter_id`),
    KEY `idx_status` (`status`),
    KEY `idx_category` (`category`),
    KEY `idx_create_time` (`create_time`),
    KEY `idx_geo_hash` (`geo_hash`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务表';

-- 初始化测试任务（增加更多样本数据）
INSERT INTO `task` (`publisher_id`, `title`, `description`, `category`, `bounty`, `status`, `deadline`, `location`, `contact_info`) VALUES
(1, '帮我取快递', '菜鸟驿站有个包裹，帮忙送到宿舍楼下', 'DELIVERY', 5.00, 0, DATE_ADD(NOW(), INTERVAL 1 DAY), '菜鸟驿站 -> 3号宿舍楼', '微信: zs2021'),
(1, '代打印论文', '30页的毕业论文，加急', 'PRINT', 10.00, 0, DATE_ADD(NOW(), INTERVAL 2 HOUR), '图书馆打印店', 'QQ: 123456'),
(2, '帮忙带饭', '中午帮忙从食堂带份套餐到实验室', 'ERRAND', 8.00, 0, DATE_ADD(NOW(), INTERVAL 3 HOUR), '一食堂 -> 计算机实验室', '电话: 138****8002'),
(3, '高数辅导', '期末考试前辅导高数，2小时', 'TUTOR', 50.00, 0, DATE_ADD(NOW(), INTERVAL 3 DAY), '图书馆自习室', '微信: ww2021'),
(1, '代领快递', '顺丰快递，今天下午五点前领取', 'DELIVERY', 6.00, 1, DATE_ADD(NOW(), INTERVAL 5 HOUR), '顺丰驿站 -> 5号宿舍楼', '微信: zs2021'),
(2, '代买奶茶', '一点点，多肉葡萄，少冰少糖', 'ERRAND', 5.00, 0, DATE_ADD(NOW(), INTERVAL 1 HOUR), '一点点奶茶店', 'QQ: 654321'),
(3, '打印资料', '考试复习资料，大约50页', 'PRINT', 15.00, 0, DATE_ADD(NOW(), INTERVAL 6 HOUR), '图书馆打印店', '电话: 138****8003'),
(4, '英语四级辅导', '考前突击辅导，主攻阅读和听力', 'TUTOR', 80.00, 0, DATE_ADD(NOW(), INTERVAL 2 DAY), '教学楼A301', '微信: zl2021');

-- ============================================================
-- 钱包交易记录表 (bounty-wallet 服务)
-- ============================================================
DROP TABLE IF EXISTS `wallet_transaction`;
CREATE TABLE `wallet_transaction` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `amount` DECIMAL(10, 2) NOT NULL COMMENT '交易金额',
    `type` VARCHAR(30) NOT NULL COMMENT '交易类型: RECHARGE(充值), WITHDRAW(提现), DEPOSIT(托管冻结), RELEASE(托管释放), EARN(赚取入账), REFUND(退款)',
    `task_id` BIGINT DEFAULT NULL COMMENT '关联任务ID',
    `balance_before` DECIMAL(10, 2) COMMENT '交易前余额',
    `balance_after` DECIMAL(10, 2) COMMENT '交易后余额',
    `description` VARCHAR(255) COMMENT '交易描述',
    `status` INT DEFAULT 1 COMMENT '状态: 0-失败, 1-成功, 2-处理中',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user` (`user_id`),
    KEY `idx_task` (`task_id`),
    KEY `idx_type` (`type`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包交易记录表';

-- 初始化测试交易记录
INSERT INTO `wallet_transaction` (`user_id`, `amount`, `type`, `balance_before`, `balance_after`, `description`, `status`) VALUES
(1, 500.00, 'RECHARGE', 0.00, 500.00, '账户充值', 1),
(2, 300.00, 'RECHARGE', 0.00, 300.00, '账户充值', 1),
(3, 1000.00, 'RECHARGE', 0.00, 1000.00, '账户充值', 1),
(4, 200.00, 'RECHARGE', 0.00, 200.00, '账户充值', 1);

-- ============================================================
-- 消息通知表 (bounty-message 服务)
-- ============================================================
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
(2, 'SYSTEM', '欢迎使用Uni-Bounty', '感谢您使用校园众包平台，开启您的赚钱之旅！', NULL, 0),
(2, 'TASK_PUBLISHED', '任务发布成功', '您的任务"帮忙带饭"已成功发布，等待接单中...', 3, 0),
(3, 'SYSTEM', '欢迎使用Uni-Bounty', '感谢您使用校园众包平台，开启您的赚钱之旅！', NULL, 0);

-- ============================================================
-- 任务评价表 (可选扩展)
-- ============================================================
DROP TABLE IF EXISTS `task_review`;
CREATE TABLE `task_review` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `reviewer_id` BIGINT NOT NULL COMMENT '评价者ID',
    `target_id` BIGINT NOT NULL COMMENT '被评价者ID',
    `score` INT NOT NULL COMMENT '评分(1-5星)',
    `content` VARCHAR(500) COMMENT '评价内容',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_task` (`task_id`),
    KEY `idx_reviewer` (`reviewer_id`),
    KEY `idx_target` (`target_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务评价表';

-- 插入测试评价数据
INSERT INTO `task_review` (`task_id`, `reviewer_id`, `target_id`, `score`, `content`) VALUES
(1, 1, 2, 5, '非常准时，服务态度很好！'),
(3, 2, 3, 4, '帮我带的饭还不错，下次继续合作！');

-- ============================================================
-- 消息去重表（用于幂等性保障）
-- ============================================================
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

-- ============================================================
-- 任务状态变更记录表（用于业务审计和问题追踪）
-- ============================================================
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
(5, 0, 1, 2, 'HUNTER', '任务被接单');

-- ============================================================
-- Seata undo_log 表 (分布式事务必需)
-- ============================================================
DROP TABLE IF EXISTS `undo_log`;
CREATE TABLE `undo_log` (
    `branch_id` BIGINT NOT NULL COMMENT 'branch transaction id',
    `xid` VARCHAR(128) NOT NULL COMMENT 'global transaction id',
    `context` VARCHAR(128) NOT NULL COMMENT 'undo_log context, such as serialization',
    `rollback_info` LONGBLOB NOT NULL COMMENT 'rollback info',
    `log_status` INT NOT NULL COMMENT '0:normal status, 1:defense status',
    `log_created` DATETIME(6) NOT NULL COMMENT 'create datetime',
    `log_modified` DATETIME(6) NOT NULL COMMENT 'modify datetime',
    UNIQUE KEY `ux_undo_log` (`xid`,`branch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AT transaction mode undo table';

-- ============================================================
-- 用户头像上传记录表（可选）
-- ============================================================
DROP TABLE IF EXISTS `user_avatar_log`;
CREATE TABLE `user_avatar_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `old_avatar` VARCHAR(255) COMMENT '旧头像URL',
    `new_avatar` VARCHAR(255) NOT NULL COMMENT '新头像URL',
    `upload_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_upload_time` (`upload_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户头像变更记录表';

-- ============================================================
-- 私聊消息表（用户间私聊功能）
-- ============================================================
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
(1, 2, '好的，谢谢！', 1, 0);

-- ============================================================
-- 任务分享记录表
-- ============================================================
DROP TABLE IF EXISTS `task_share_log`;
CREATE TABLE `task_share_log` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `user_id` BIGINT NOT NULL COMMENT '分享者ID',
    `share_type` VARCHAR(20) NOT NULL COMMENT '分享类型: WECHAT, QQ, WEIBO, LINK',
    `share_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_task` (`task_id`),
    KEY `idx_user` (`user_id`),
    KEY `idx_share_time` (`share_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务分享记录表';

-- ============================================================
-- 任务评论表（支持多层嵌套回复）
-- ============================================================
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

-- ============================================================
-- 用户收藏表
-- ============================================================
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

-- ============================================================
-- 举报记录表
-- ============================================================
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

-- ============================================================
-- 邀请奖励记录表（阶段2）
-- ============================================================
DROP TABLE IF EXISTS `invite_reward`;
CREATE TABLE `invite_reward` (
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

-- ============================================================
-- 信用分变更记录表（阶段2）
-- ============================================================
DROP TABLE IF EXISTS `credit_log`;
CREATE TABLE `credit_log` (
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

-- ============================================================
-- 用户任务行为表（推荐系统用）
-- ============================================================
DROP TABLE IF EXISTS `user_task_behavior`;
CREATE TABLE `user_task_behavior` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `behavior_type` VARCHAR(20) NOT NULL COMMENT '行为类型: VIEW(浏览), CLICK(点击), FAVORITE(收藏), GRAB(抢单), COMPLETE(完成)',
    `category` VARCHAR(50) COMMENT '任务分类（冗余存储便于推荐计算）',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_task_id` (`task_id`),
    KEY `idx_behavior` (`user_id`, `behavior_type`),
    KEY `idx_category` (`user_id`, `category`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户任务行为表';

-- 插入一些测试行为数据
INSERT INTO `user_task_behavior` (`user_id`, `task_id`, `behavior_type`, `category`) VALUES
(1, 1, 'VIEW', 'DELIVERY'),
(1, 2, 'VIEW', 'PRINT'),
(1, 3, 'GRAB', 'ERRAND'),
(2, 1, 'VIEW', 'DELIVERY'),
(2, 1, 'GRAB', 'DELIVERY'),
(2, 4, 'VIEW', 'TUTOR'),
(3, 2, 'VIEW', 'PRINT'),
(3, 5, 'GRAB', 'DELIVERY');

-- ============================================================
-- 数据库初始化完成
-- ============================================================
SELECT '✅ Uni-Bounty数据库初始化完成！' AS status;