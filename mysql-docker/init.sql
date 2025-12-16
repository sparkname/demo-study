-- ============================================================
-- Uni-Bounty 校园众包系统 - 数据库初始化脚本
-- ============================================================

-- 1. 创建数据库
CREATE DATABASE IF NOT EXISTS bounty_db DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 2. 进入数据库
USE bounty_db;

-- ============================================================
-- 用户表 (bounty-user 服务)
-- ============================================================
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
    `status` INT DEFAULT 1 COMMENT '状态: 0-禁用, 1-正常',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 初始化测试用户
INSERT INTO `user` (`username`, `password`, `nickname`, `role`, `balance`, `reputation_score`) VALUES
('2021001', '123456', '张三', 'STUDENT', 500.00, 100),
('2021002', '123456', '李四', 'STUDENT', 300.00, 95),
('2021003', '123456', '王五', 'STUDENT', 1000.00, 100),
('admin', 'admin123', '管理员', 'ADMIN', 0.00, 100);

-- ============================================================
-- 任务表 (bounty-task 服务)
-- ============================================================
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
    `grab_time` DATETIME DEFAULT NULL COMMENT '抢单时间',
    `complete_time` DATETIME DEFAULT NULL COMMENT '完成时间',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_publisher` (`publisher_id`),
    KEY `idx_hunter` (`hunter_id`),
    KEY `idx_status` (`status`),
    KEY `idx_category` (`category`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务表';

-- 初始化测试任务
INSERT INTO `task` (`publisher_id`, `title`, `description`, `category`, `bounty`, `status`, `deadline`, `location`) VALUES
(1, '帮我取快递', '菜鸟驿站有个包裹，帮忙送到宿舍楼下', 'DELIVERY', 5.00, 0, DATE_ADD(NOW(), INTERVAL 1 DAY), '菜鸟驿站 -> 3号宿舍楼'),
(1, '代打印论文', '30页的毕业论文，加急', 'PRINT', 10.00, 0, DATE_ADD(NOW(), INTERVAL 2 HOUR), '图书馆打印店'),
(2, '帮忙带饭', '中午帮忙从食堂带份套餐到实验室', 'ERRAND', 8.00, 0, DATE_ADD(NOW(), INTERVAL 3 HOUR), '一食堂 -> 计算机实验室'),
(3, '高数辅导', '期末考试前辅导高数，2小时', 'TUTOR', 50.00, 0, DATE_ADD(NOW(), INTERVAL 3 DAY), '图书馆自习室');

-- ============================================================
-- 钱包交易记录表 (bounty-wallet 服务)
-- ============================================================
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
    KEY `idx_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='钱包交易记录表';

-- ============================================================
-- Seata undo_log 表 (分布式事务必需)
-- ============================================================
CREATE TABLE IF NOT EXISTS `undo_log` (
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
-- 任务评价表 (可选扩展)
-- ============================================================
CREATE TABLE `task_review` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `task_id` BIGINT NOT NULL COMMENT '任务ID',
    `reviewer_id` BIGINT NOT NULL COMMENT '评价者ID',
    `target_id` BIGINT NOT NULL COMMENT '被评价者ID',
    `score` INT NOT NULL COMMENT '评分(1-5星)',
    `content` VARCHAR(500) COMMENT '评价内容',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_task` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务评价表';