# 🧪 Uni-Bounty 启动测试指南

## 环境检查清单

### Docker 容器状态
确保以下容器正在运行：
- ✅ MySQL (端口 3307)
- ✅ Redis (端口 6379)
- ✅ Nacos (端口 8848)
- ✅ RocketMQ (端口 9876)
- ✅ MinIO (端口 9000, 控制台 9001)
- ✅ Seata (端口 8091)
- ✅ Sentinel (端口 8080, 改成 8858 避免冲突)

### 启动顺序
```
1. MySQL, Redis, Nacos, RocketMQ (基础设施)
2. Seata Server (分布式事务协调器)
3. bounty-gateway (网关 :8080)
4. bounty-user (用户服务 :8081)
5. bounty-task (任务服务 :8082)
6. bounty-wallet (钱包服务 :8083)
```

## 数据库初始化

如果 MySQL 是全新启动，执行初始化脚本：
```sql
-- 连接到 MySQL
mysql -h 127.0.0.1 -P 3307 -u root -proot

-- 执行初始化脚本
source C:/Users/lin/Desktop/mysql-bigwork/demo-study/mysql-docker/init.sql
```

## API 测试流程

### 1️⃣ 用户注册
```bash
curl -X POST "http://localhost:8080/user/register" ^
  -H "Content-Type: application/json" ^
  -d "{\"username\":\"test001\",\"password\":\"123456\",\"nickname\":\"测试用户\"}"
```

### 2️⃣ 用户登录 (获取Token)
```bash
# 使用预置用户登录
curl -X POST "http://localhost:8080/user/login?username=2021001&password=123456"
```

响应示例：
```json
{
  "code": 200,
  "data": {
    "tokenInfo": {
      "tokenName": "satoken",
      "tokenValue": "xxxxxxxxxx"
    },
    "userInfo": {
      "id": 1,
      "username": "2021001",
      "nickname": "张三",
      "balance": 500.00,
      "reputationScore": 100
    }
  }
}
```

### 3️⃣ 获取用户信息 (需Token)
```bash
curl -X GET "http://localhost:8080/user/info" ^
  -H "satoken: <token-value>"
```

### 4️⃣ 查看待抢任务列表
```bash
curl -X GET "http://localhost:8080/task/waiting"
```

### 5️⃣ 发布任务 (需Token + 余额)
```bash
curl -X POST "http://localhost:8080/task/publish" ^
  -H "Content-Type: application/json" ^
  -H "satoken: <token-value>" ^
  -d "{\"title\":\"帮我取快递\",\"description\":\"菜鸟驿站有包裹\",\"category\":\"DELIVERY\",\"bounty\":5.00,\"location\":\"菜鸟驿站\"}"
```

### 6️⃣ 🔥 抢单 (核心功能)
```bash
# 用另一个用户登录
curl -X POST "http://localhost:8080/user/login?username=2021002&password=123456"

# 抢单
curl -X POST "http://localhost:8080/task/1/grab" ^
  -H "satoken: <hunter-token>"
```

成功响应：
```json
{"success":true,"message":"🎉 抢单成功！请尽快完成任务"}
```

### 7️⃣ 提交任务完成
```bash
curl -X POST "http://localhost:8080/task/1/submit" ^
  -H "satoken: <hunter-token>"
```

### 8️⃣ 验收任务 (触发分布式事务)
```bash
# 发布者验收
curl -X POST "http://localhost:8080/task/1/confirm" ^
  -H "satoken: <publisher-token>"
```

### 9️⃣ 查看交易记录
```bash
curl -X GET "http://localhost:8080/wallet/transactions" ^
  -H "satoken: <token-value>"
```

## 高并发抢单测试

使用 Apache Bench 或 JMeter 进行压测：
```bash
# 100 个并发请求抢同一个任务
ab -n 100 -c 100 -H "satoken: xxx" -X POST http://localhost:8080/task/1/grab
```

预期结果：只有 1 个请求成功，其他 99 个返回"任务已被抢走"

## 分布式事务测试

1. 在 `WalletController` 的 `/wallet/test/rollback` 接口模拟异常
2. 发布任务后，验收时调用此接口观察 Seata 回滚

## 常见问题

### Q: 服务启动报错 "Connection refused to Nacos"
A: 确保 Nacos 已启动：
```bash
docker ps | findstr nacos
```

### Q: 抢单时报 "Redis connection failed"
A: 检查 Redis 连接：
```bash
redis-cli -h 127.0.0.1 -p 6379 ping
```

### Q: 分布式事务不生效
A: 确保：
1. Seata Server 已启动
2. 各服务的 application.yml 中 seata 配置正确
3. 数据库中有 undo_log 表

### Q: RocketMQ 消息消费失败
A: 检查 RocketMQ 状态：
```bash
docker logs rocketmq-broker
```
