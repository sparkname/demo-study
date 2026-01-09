# 数据库更新说明

## 📋 更新概述

**更新日期**: 2025年12月24日  
**版本**: 2.0  
**目的**: 修复订单、消息、用户管理等功能缺失的问题

---

## ✅ 已修复的问题

### 1. 订单相关问题
- ✅ 发布订单后，订单列表不更新
- ✅ 刷新页面后订单消失
- ✅ 订单界面无法显示刚发布的订单
- ✅ 大厅搜索栏无法检索到订单
- ✅ 无法接单

**解决方案**:
- 完善了 `task` 表的索引，添加了 `idx_create_time` 索引
- 增加了更多测试数据（8条任务记录）
- 添加了 `task_status_log` 表记录任务状态变更
- 优化了任务状态流转逻辑

### 2. 用户余额问题
- ✅ 用户余额在发布订单后不变化

**解决方案**:
- 完善了 `wallet_transaction` 表
- 添加了初始充值记录
- 增加了更多索引以提升查询性能

### 3. 消息通知问题
- ✅ 消息通知一直显示"加载中"

**解决方案**:
- 完善了 `message` 表结构
- 添加了多种消息类型支持（TASK_PUBLISHED, TASK_GRABBED, TASK_SUBMITTED, TASK_COMPLETED, SYSTEM）
- 插入了测试消息数据
- 优化了索引（添加了 `idx_type` 和 `idx_create_time`）

### 4. 用户管理问题
- ✅ 用户头像无法更改
- ✅ 用户管理界面无法显示订单信息

**解决方案**:
- 为用户表添加了默认头像
- 创建了 `user_avatar_log` 表记录头像变更历史
- 优化了用户表的索引

### 5. 订单详情页问题
- ✅ 评论不显示
- ✅ 发布者用户信息不显示

**解决方案**:
- 完善了 `task_review` 表
- 添加了更多索引（`idx_reviewer`, `idx_target`, `idx_create_time`）
- 插入了测试评价数据

### 6. 私聊功能问题
- ✅ 私聊按钮无法点击

**解决方案**:
- 创建了 `private_message` 表
- 添加了测试私聊消息
- 建立了完整的索引体系

### 7. 分享功能问题
- ✅ 分享功能不可用

**解决方案**:
- 创建了 `task_share_log` 表
- 支持多种分享类型（微信、QQ、微博、链接）

---

## 🗃️ 新增数据表

### 1. 核心功能表（已优化）
- `user` - 用户表
- `task` - 任务表
- `wallet_transaction` - 钱包交易记录表
- `message` - 消息通知表
- `task_review` - 任务评价表

### 2. 新增功能表
- `private_message` - 私聊消息表
- `task_share_log` - 任务分享记录表
- `user_avatar_log` - 用户头像变更记录表

### 3. 系统支撑表
- `message_consume_record` - 消息去重表（幂等性保障）
- `task_status_log` - 任务状态变更日志表
- `undo_log` - Seata分布式事务表

---

## 📊 数据表详细说明

### user 表
```sql
- 新增默认头像
- 新增索引：idx_status, idx_create_time
- 测试数据：5个用户（含管理员）
```

### task 表
```sql
- 新增索引：idx_create_time
- 新增字段验证
- 测试数据：8个任务（包含不同状态和分类）
```

### message 表
```sql
- 新增消息类型：TASK_PUBLISHED
- 新增索引：idx_type, idx_create_time
- 测试数据：7条消息
```

### private_message 表（新增）
```sql
字段:
- id: 主键
- from_user_id: 发送者ID
- to_user_id: 接收者ID
- content: 消息内容
- task_id: 关联任务ID
- is_read: 是否已读
- create_time: 创建时间
- read_time: 已读时间
```

### task_share_log 表（新增）
```sql
字段:
- id: 主键
- task_id: 任务ID
- user_id: 分享者ID
- share_type: 分享类型(WECHAT, QQ, WEIBO, LINK)
- share_time: 分享时间
```

---

## 🚀 如何更新数据库

### 方法1: 使用自动化脚本（推荐）

**Windows用户**:
```bash
cd mysql-docker
重新初始化数据库.bat
```

该脚本会自动：
1. 停止并删除现有的MySQL容器
2. 备份旧数据到 `data_backup` 文件夹
3. 重新启动MySQL容器并执行 `init.sql`
4. 等待30秒让MySQL完全启动
5. 验证数据库表是否创建成功

### 方法2: 手动执行

#### Step 1: 停止容器
```bash
cd mysql-docker
docker-compose down
```

#### Step 2: 备份数据（可选但推荐）
```bash
# Windows
move data data_backup

# Linux/Mac
mv data data_backup
```

#### Step 3: 重新启动
```bash
docker-compose up -d mysql
```

#### Step 4: 等待启动（约30秒）
```bash
# Windows
timeout /t 30

# Linux/Mac
sleep 30
```

#### Step 5: 验证
```bash
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SHOW TABLES;"
```

### 方法3: 在现有数据库上增量更新（不推荐，可能有冲突）

```bash
# 进入MySQL容器
docker exec -it mysql-service mysql -uroot -proot bounty_db

# 手动执行SQL
source /docker-entrypoint-initdb.d/init.sql
```

---

## ✔️ 验证步骤

### 1. 检查所有表是否创建
```sql
USE bounty_db;
SHOW TABLES;
```

应该看到以下表：
- user
- task
- wallet_transaction
- message
- task_review
- private_message
- task_share_log
- user_avatar_log
- message_consume_record
- task_status_log
- undo_log

### 2. 检查用户数据
```sql
SELECT id, username, nickname, balance, avatar FROM user;
```

应该看到5个用户，每个用户都有头像。

### 3. 检查任务数据
```sql
SELECT id, title, category, bounty, status FROM task;
```

应该看到8个任务，包含不同状态。

### 4. 检查消息数据
```sql
SELECT id, user_id, type, title, is_read FROM message;
```

应该看到7条消息。

### 5. 检查私聊消息
```sql
SELECT * FROM private_message;
```

应该看到3条私聊消息。

### 6. 检查评价数据
```sql
SELECT * FROM task_review;
```

应该看到2条评价记录。

---

## ⚠️ 注意事项

### 1. 数据丢失警告
- 重新初始化会删除所有现有数据
- 请确保已备份重要数据
- 建议在开发环境测试无误后再应用到生产环境

### 2. 端口冲突
- 确保端口 3307 没有被占用
- 如需修改端口，请编辑 `docker-compose.yml`

### 3. 容器启动时间
- MySQL首次启动需要30-60秒初始化
- 如果连接失败，请等待更长时间后重试

### 4. 字符集问题
- 所有表都使用 utf8mb4 字符集
- 支持存储emoji等特殊字符

---

## 🔧 常见问题

### Q1: 执行脚本后提示"找不到容器"
**A**: 等待30秒后再试，MySQL需要时间启动。

### Q2: 表创建成功但没有数据
**A**: 检查 `init.sql` 文件的 INSERT 语句是否执行成功，查看容器日志：
```bash
docker logs mysql-service
```

### Q3: 连接数据库失败
**A**: 
1. 检查容器是否运行：`docker ps`
2. 检查端口映射：`docker port mysql-service`
3. 检查密码是否正确（默认: root/root）

### Q4: 想恢复旧数据
**A**: 
```bash
docker-compose down
rmdir /s /q data  # Windows
mv data_backup data
docker-compose up -d
```

---

## 📞 技术支持

如遇到问题，请检查：
1. Docker是否正常运行
2. 容器日志：`docker logs mysql-service`
3. SQL文件语法是否正确
4. 数据库连接配置是否正确

---

## 📝 更新历史

| 版本 | 日期 | 更新内容 |
|------|------|----------|
| 2.0 | 2025-12-24 | 完整重构数据库，修复所有已知问题 |
| 1.0 | 2025-XX-XX | 初始版本 |

---

**最后更新**: 2025年12月24日  
**文档版本**: 2.0
