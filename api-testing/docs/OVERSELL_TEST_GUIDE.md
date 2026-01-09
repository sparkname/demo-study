# 🔥 高并发抢单 & 超卖测试指南

> **目标**: 验证基于 Redis Lua 脚本的分布式锁是否能有效防止"超卖"问题（即 1 个任务被多个人抢到）

---

## 📋 目录

1. [测试场景说明](#测试场景说明)
2. [测试前准备](#测试前准备)
3. [使用测试脚本](#使用测试脚本)
4. [JMeter 测试配置](#jmeter-测试配置)
5. [验证结果方法](#验证结果方法)
6. [超卖问题排查](#超卖问题排查)
7. [架构优化建议](#架构优化建议)

---

## 🎯 测试场景说明

### 业务背景
校园众包平台的核心场景是"任务抢单"：
- 发布者发布一个悬赏任务 (status=0, 待抢)
- 多个猎人同时点击"抢单"按钮
- **只有一个猎人能成功抢到任务**

### 当前架构
```
请求 → Sentinel限流 → Redis Lua原子操作 → RocketMQ异步写库 → MySQL
       (QPS保护)      (CAS抢单)          (削峰填谷)        (最终一致)
```

### 核心 Lua 脚本
```lua
local statusKey = KEYS[1]
local hunterKey = KEYS[2]
local hunterId = ARGV[1]
local currentStatus = redis.call('GET', statusKey)

if currentStatus == '0' then        -- 0 = 待抢
    redis.call('SET', statusKey, '1') -- 1 = 进行中
    redis.call('SET', hunterKey, hunterId)
    return 1  -- 成功
else
    return 0  -- 失败（已被抢或不可用）
end
```

---

## 📦 测试前准备

### 1. 确保服务启动

```powershell
# 检查各服务是否正常
# Gateway: 8080, User: 8081, Task: 8082, Wallet: 8083
curl http://localhost:8082/task/1001
```

### 2. 准备测试任务

**方法一：使用 API 创建新任务**

```powershell
# 1. 登录获取 Token
$loginResult = Invoke-RestMethod -Uri "http://localhost:8080/user/login" `
  -Method Post -ContentType "application/json" `
  -Body '{"username":"2021001","password":"123456"}'

$token = $loginResult.data.tokenValue

# 2. 发布测试任务
$headers = @{ "Authorization" = "Bearer $token" }
$taskBody = @{
    title = "高并发测试任务"
    description = "用于超卖测试"
    bounty = 10.00
    category = "快递代取"
    address = "测试地址"
    deadline = "2026-01-10T12:00:00"
} | ConvertTo-Json

$newTask = Invoke-RestMethod -Uri "http://localhost:8080/task/publish" `
  -Method Post -Headers $headers -ContentType "application/json" -Body $taskBody

Write-Host "创建任务ID: $($newTask.data.id)"
```

**方法二：直接操作数据库**

```sql
-- 创建测试任务
INSERT INTO task (title, description, bounty, status, publisher_id, create_time) 
VALUES ('高并发测试任务', '用于超卖测试', 10.00, 0, 1, NOW());

-- 记录任务ID
SELECT LAST_INSERT_ID();
```

### 3. 预热 Redis 缓存

```bash
# 连接 Redis
redis-cli

# 设置任务状态为待抢
SET task:status:1001 "0"

# 清除可能存在的猎人ID
DEL task:hunter:1001

# 验证
GET task:status:1001
```

### 4. 生成测试用户 Token（可选）

如果需要使用真实 Token 进行测试：

```javascript
// 使用 Node.js 批量登录获取 Token
const axios = require('axios');
const fs = require('fs');

async function generateTokens() {
    const tokens = [];
    
    for (let i = 1; i <= 500; i++) {
        const username = `test_user_${i}`;
        try {
            const res = await axios.post('http://localhost:8080/user/login', {
                username: username,
                password: '123456'
            });
            tokens.push(res.data.data.tokenValue);
        } catch (e) {
            console.log(`用户 ${username} 登录失败`);
        }
    }
    
    fs.writeFileSync('tokens.txt', tokens.join('\n'));
    console.log(`已生成 ${tokens.length} 个 Token`);
}

generateTokens();
```

> **提示**: 对于测试环境，可以临时在后端关闭 Token 验证，或者使用 X-User-Id Header 直接传递用户ID。

---

## 🚀 使用测试脚本

### 方法一：Python 脚本 (推荐)

```powershell
# 安装依赖
pip install requests aiohttp

# 运行测试 (500 并发抢任务 1001)
cd c:\Users\lin\Desktop\demo-study\api-testing\scripts
python high-concurrency-test.py --users 500 --task_id 1001

# 使用异步模式（更高性能）
python high-concurrency-test.py --users 500 --task_id 1001 --async

# 自定义服务地址
python high-concurrency-test.py --base_url http://192.168.1.100:8082 --users 200 --task_id 1001
```

### 方法二：PowerShell 脚本

```powershell
# 运行测试 (200 并发抢任务 1001)
cd c:\Users\lin\Desktop\demo-study\api-testing\scripts
.\oversell-test.ps1 -ConcurrentUsers 200 -TaskId 1001 -BaseUrl "http://localhost:8082"
```

### 方法三：Java 程序

```powershell
# 编译
cd c:\Users\lin\Desktop\demo-study\api-testing\scripts
javac HighConcurrencyGrabTest.java

# 运行 (参数: 并发数 任务ID 服务地址)
java HighConcurrencyGrabTest 500 1001 http://localhost:8082
```

---

## 📊 JMeter 测试配置

### 完整测试计划步骤

#### 1. 创建测试计划

1. 打开 JMeter
2. 右键 **Test Plan** → **Add** → **Threads (Users)** → **Thread Group**

#### 2. 配置线程组

```
Thread Group 配置:
├── Number of Threads (users): 200
├── Ramp-Up Period (seconds): 0    # 立即启动所有线程
├── Loop Count: 1
└── Same user on each iteration: ✓
```

#### 3. 添加 HTTP 请求

1. 右键 **Thread Group** → **Add** → **Sampler** → **HTTP Request**

```
HTTP Request 配置:
├── Protocol: http
├── Server Name or IP: localhost
├── Port Number: 8082
├── Method: POST
├── Path: /task/1001/grab
└── Content encoding: UTF-8
```

#### 4. 添加 HTTP Header Manager

1. 右键 **Thread Group** → **Add** → **Config Element** → **HTTP Header Manager**

```
Headers:
├── Content-Type: application/json
├── Authorization: Bearer test_token_${__threadNum}
└── X-User-Id: ${__threadNum}
```

> `${__threadNum}` 是 JMeter 内置变量，返回当前线程编号

#### 5. 添加响应断言

1. 右键 **HTTP Request** → **Add** → **Assertions** → **JSON Assertion**

```
JSON Path: $.success
Expected Value: true
```

#### 6. 添加监听器

1. **View Results Tree** - 查看详细响应
2. **Summary Report** - 统计摘要
3. **Aggregate Report** - 聚合报告

右键 **Thread Group** → **Add** → **Listener** → 选择上述监听器

#### 7. 保存并运行

1. 保存测试计划为 `oversell-test.jmx`
2. 点击绿色三角形按钮运行
3. 查看 **Summary Report** 中的结果

### JMeter CLI 运行

```bash
# 无界面运行（推荐用于高并发）
jmeter -n -t oversell-test.jmx -l result.jtl -e -o report/

# 生成 HTML 报告
jmeter -g result.jtl -o html-report/
```

---

## ✅ 验证结果方法

测试完成后，需要从多个维度验证是否存在超卖：

### 1. 检查 MySQL 数据库

```sql
-- 查看任务最终状态
SELECT id, status, hunter_id, publisher_id, update_time 
FROM task 
WHERE id = 1001;

-- 预期结果:
-- status = 1 (进行中)
-- hunter_id = 抢单成功的用户ID (只有一个)

-- 检查是否有状态变更记录
SELECT * FROM task_status_log WHERE task_id = 1001 ORDER BY create_time;

-- 检查消息消费记录（幂等性）
SELECT * FROM message_consume_record 
WHERE topic = 'TASK_GRABBED' 
ORDER BY create_time DESC 
LIMIT 10;
```

### 2. 检查 Redis 缓存

```bash
redis-cli

# 查看任务状态
GET task:status:1001
# 预期: "1"

# 查看抢单者ID
GET task:hunter:1001
# 预期: 抢单成功的用户ID

# 查看消息消费标记
KEYS msg:consuming:*
KEYS msg:consumed:*
```

### 3. 检查 RocketMQ 消息

```bash
# 查看消息积压情况
mqadmin consumerProgress -g task-grab-group -n localhost:9876

# 查看 Topic 状态
mqadmin topicStatus -t TASK_GRABBED -n localhost:9876
```

### 4. 检查服务日志

```bash
# 搜索抢单成功日志
grep "抢单成功" stock-service/logs/stock-service.log

# 搜索 MQ 消费日志
grep "抢单数据已持久化" stock-service/logs/stock-service.log
```

---

## 🔍 超卖问题排查

### 判定标准

如果出现以下情况，说明存在超卖：

1. **数据库**: `hunter_id` 被更新多次，或有多条 status=1 的记录
2. **Redis**: 同一任务的消费标记有多条
3. **日志**: 多个 "抢单成功" 日志，且用户ID不同
4. **测试结果**: `successCount > 1`

### 可能原因及排查

#### 原因1: Redis Lua 脚本未正确执行

**症状**: 多个请求都返回 success=true

**排查**:
```java
// 检查 Lua 脚本是否正确
// 确保使用 DefaultRedisScript 而非字符串直接执行
DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
redisScript.setScriptText(luaScript);
redisScript.setResultType(Long.class);
```

**修复**: 确保 Lua 脚本使用 `redis.call('GET', ...)` 而非 `redis.call('get', ...)`

#### 原因2: Redis 状态未预热

**症状**: 每个请求都从数据库加载状态，导致并发穿透

**排查**:
```java
// 检查预热逻辑
if (currentRedisStatus == null) {
    // 这里可能存在竞争条件
    redisTemplate.opsForValue().set(statusKey, statusToCache, 24, TimeUnit.HOURS);
}
```

**修复**: 使用 `SETNX` 防止并发预热

```java
// 改进版预热逻辑
Boolean wasSet = redisTemplate.opsForValue()
    .setIfAbsent(statusKey, statusToCache, 24, TimeUnit.HOURS);
if (!wasSet) {
    // 其他线程已经设置，重新读取
    currentRedisStatus = redisTemplate.opsForValue().get(statusKey);
}
```

#### 原因3: MQ 消费者未做幂等处理

**症状**: 同一条消息被处理多次

**排查**:
```sql
-- 检查是否有重复消费记录
SELECT topic, consumer_group, message_id, COUNT(*) as cnt
FROM message_consume_record
GROUP BY topic, consumer_group, message_id
HAVING cnt > 1;
```

**修复**: 确保使用唯一约束 + 幂等检查

```java
// 使用 IdempotentService 进行双重检查
if (idempotentService.isMessageConsumed(TOPIC, GROUP, messageId)) {
    return; // 已处理，跳过
}
if (!idempotentService.tryMarkConsuming(TOPIC, GROUP, messageId)) {
    return; // 正在处理，跳过
}
```

#### 原因4: 数据库事务隔离级别问题

**症状**: 同一时刻读到相同的旧状态

**排查**: 检查 MySQL 事务隔离级别

```sql
SHOW VARIABLES LIKE 'transaction_isolation';
-- 应该是 REPEATABLE-READ 或更高
```

**修复**: 在 MySQL 层面使用乐观锁

```sql
UPDATE task 
SET status = 1, hunter_id = ? 
WHERE id = ? AND status = 0;

-- 检查影响行数，如果为 0 说明已被抢走
```

#### 原因5: 缓存与数据库不一致

**症状**: Redis 状态是 0，但数据库已经是 1

**排查**:
```bash
# 对比 Redis 和 MySQL 状态
redis-cli GET task:status:1001
mysql -e "SELECT status FROM task WHERE id = 1001"
```

**修复**: 实现定期同步任务

```java
@Scheduled(fixedRate = 60000)
public void syncTaskStatus() {
    // 同步所有待抢任务的状态到 Redis
    taskService.syncAllTaskStatusToRedis();
}
```

---

## 💡 架构优化建议

### 1. 增加分布式锁（Redisson）

```java
RLock lock = redissonClient.getLock("task:lock:" + taskId);
try {
    if (lock.tryLock(5, 10, TimeUnit.SECONDS)) {
        // 执行抢单逻辑
    }
} finally {
    lock.unlock();
}
```

### 2. 使用 Redis 事务

```java
List<Object> results = redisTemplate.execute(new SessionCallback<List<Object>>() {
    @Override
    public List<Object> execute(RedisOperations operations) {
        operations.watch("task:status:" + taskId);
        operations.multi();
        operations.opsForValue().set("task:status:" + taskId, "1");
        operations.opsForValue().set("task:hunter:" + taskId, hunterId.toString());
        return operations.exec();
    }
});
```

### 3. 数据库层面最终兜底

```java
// 即使 Redis 返回成功，数据库更新也要校验
int rows = taskMapper.grabTask(taskId, hunterId, 0);  // status=0 作为条件
if (rows == 0) {
    // 补偿：回滚 Redis 状态
    redisTemplate.opsForValue().set("task:status:" + taskId, "1");
    throw new BusinessException("抢单失败，任务已被抢");
}
```

### 4. 监控告警

```java
// Prometheus + Grafana 监控
Counter grabSuccessCounter = Counter.builder("task_grab_success")
    .tag("taskId", taskId.toString())
    .register(registry);

if (successCount > 1) {
    // 发送告警
    alertService.sendOversellAlert(taskId, successCount);
}
```

---

## 📌 快速测试清单

- [ ] 1. 服务已启动 (8080, 8081, 8082, 8083)
- [ ] 2. 测试任务已创建 (status=0)
- [ ] 3. Redis 状态已预热 (`task:status:{id}` = "0")
- [ ] 4. 运行并发测试脚本
- [ ] 5. 检查测试结果 (successCount 应该 = 1)
- [ ] 6. 验证数据库状态
- [ ] 7. 验证 Redis 状态
- [ ] 8. 查看服务日志

---

**Made with ❤️ for Uni-Bounty Campus Crowdsourcing Platform**
