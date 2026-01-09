-- =====================================================
-- Uni-Bounty 新功能模块数据库迁移
-- 模块: bounty-circle (社区圈子) + bounty-analytics (数据分析)
-- 执行: source mysql-docker/migration_new_modules.sql
-- =====================================================

USE bounty_db;

-- =====================================================
-- 社区圈子模块表结构
-- =====================================================

-- 帖子表
CREATE TABLE IF NOT EXISTS circle_post (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '帖子ID',
    user_id BIGINT NOT NULL COMMENT '发布者ID',
    type VARCHAR(20) NOT NULL COMMENT '帖子类型: LOST_FOUND/WARNING/EXPERIENCE',
    title VARCHAR(100) NOT NULL COMMENT '标题',
    content TEXT COMMENT '内容',
    images VARCHAR(500) COMMENT '图片URL，逗号分隔',
    location VARCHAR(100) COMMENT '相关地点',
    item_type VARCHAR(50) COMMENT '失物类型：卡/钥匙/手机等',
    contact VARCHAR(100) COMMENT '联系方式',
    status TINYINT DEFAULT 0 COMMENT '0-有效 1-已解决 2-已删除',
    view_count INT DEFAULT 0 COMMENT '浏览量',
    like_count INT DEFAULT 0 COMMENT '点赞数',
    comment_count INT DEFAULT 0 COMMENT '评论数',
    is_top TINYINT DEFAULT 0 COMMENT '是否置顶',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_user_id (user_id),
    INDEX idx_type (type),
    INDEX idx_status (status),
    INDEX idx_create_time (create_time DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区帖子表';

-- 评论表
CREATE TABLE IF NOT EXISTS circle_comment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '评论ID',
    post_id BIGINT NOT NULL COMMENT '帖子ID',
    user_id BIGINT NOT NULL COMMENT '评论者ID',
    content VARCHAR(500) NOT NULL COMMENT '评论内容',
    parent_id BIGINT DEFAULT NULL COMMENT '回复的评论ID（二级评论）',
    reply_to_user_id BIGINT DEFAULT NULL COMMENT '回复的用户ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_post_id (post_id),
    INDEX idx_user_id (user_id),
    INDEX idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子评论表';

-- 点赞表
CREATE TABLE IF NOT EXISTS circle_like (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '点赞ID',
    post_id BIGINT NOT NULL COMMENT '帖子ID',
    user_id BIGINT NOT NULL COMMENT '点赞用户ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
    UNIQUE KEY uk_post_user (post_id, user_id),
    INDEX idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='帖子点赞表';

-- =====================================================
-- 数据分析模块表结构
-- =====================================================

-- 每日统计汇总表
CREATE TABLE IF NOT EXISTS analytics_daily_summary (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    stat_date DATE NOT NULL COMMENT '统计日期',
    total_gmv DECIMAL(12, 2) DEFAULT 0 COMMENT '当日GMV',
    task_published INT DEFAULT 0 COMMENT '发布任务数',
    task_grabbed INT DEFAULT 0 COMMENT '抢单数',
    task_completed INT DEFAULT 0 COMMENT '完成数',
    task_reviewed INT DEFAULT 0 COMMENT '评价数',
    new_users INT DEFAULT 0 COMMENT '新增用户数',
    active_users INT DEFAULT 0 COMMENT '活跃用户数',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_stat_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日统计汇总表';

-- 用户行为画像表
CREATE TABLE IF NOT EXISTS user_portrait (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL COMMENT '用户ID',
    user_type VARCHAR(20) DEFAULT 'BALANCED' COMMENT '用户类型: PUBLISHER/HUNTER/BALANCED',
    publish_count INT DEFAULT 0 COMMENT '发布任务数',
    grab_count INT DEFAULT 0 COMMENT '接单数',
    complete_count INT DEFAULT 0 COMMENT '完成数',
    total_spend DECIMAL(12, 2) DEFAULT 0 COMMENT '总消费',
    total_earn DECIMAL(12, 2) DEFAULT 0 COMMENT '总收入',
    avg_rating DECIMAL(3, 2) DEFAULT 5.00 COMMENT '平均评分',
    last_active_time DATETIME COMMENT '最后活跃时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户画像表';

-- AI 客服问答知识库
CREATE TABLE IF NOT EXISTS ai_faq (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    question VARCHAR(200) NOT NULL COMMENT '问题',
    answer TEXT NOT NULL COMMENT '回答',
    category VARCHAR(50) COMMENT '分类: WALLET/TASK/ACCOUNT/OTHER',
    keywords VARCHAR(200) COMMENT '关键词，逗号分隔',
    hit_count INT DEFAULT 0 COMMENT '命中次数',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_category (category),
    FULLTEXT INDEX ft_question (question, keywords)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI客服问答知识库';

-- 插入常见问题数据
INSERT INTO ai_faq (question, answer, category, keywords) VALUES
('怎么提现', '您可以在"我的"页面点击"钱包"，进入钱包页面后点击"提现"按钮，输入提现金额即可。提现通常在1-3个工作日内到账。', 'WALLET', '提现,取钱,转账'),
('钱怎么冻结了', '当您发布任务时，系统会自动冻结相应的赏金金额作为托管，确保猎人完成任务后能收到报酬。任务完成或取消后，资金会自动解冻或支付给猎人。', 'WALLET', '冻结,托管,资金'),
('怎么发布任务', '在首页点击右下角的"发布"按钮，填写任务标题、描述、赏金等信息，确认后即可发布任务。', 'TASK', '发布,发任务,创建'),
('怎么抢单', '在任务大厅找到您想接的任务，点击进入任务详情，点击"立即抢单"按钮即可。抢单成功后请尽快完成任务。', 'TASK', '抢单,接单,接任务'),
('怎么取消任务', '在"我的订单"页面找到您发布的任务，只有状态为"待抢单"的任务可以取消。点击任务进入详情页，点击"取消任务"即可。', 'TASK', '取消,撤销'),
('怎么注册', '首次使用时，在登录页面点击"注册"，输入手机号和密码即可完成注册。新用户注册后会获得初始余额。', 'ACCOUNT', '注册,新用户,开户'),
('怎么修改密码', '进入"我的"页面，点击右上角设置图标，选择"账号安全"，点击"修改密码"即可。', 'ACCOUNT', '密码,修改密码,忘记密码'),
('评价怎么写', '任务完成并确认后，您可以在任务详情页对对方进行评价。点击"评价"按钮，选择评分并输入评价内容即可。', 'TASK', '评价,评分,打分');

SELECT 'New modules migration completed!' AS result;
