# 🎯 Uni-Bounty 校园众包平台

基于 **Spring Cloud Alibaba** 的高并发校园任务即时抢单平台

## 📋 项目概述

### 核心场景
```
发布任务 -> 瞬时高并发抢单 -> 异步通知 -> 履约 -> 资金结算
```

### 技术栈
| 组件 | 技术选型 |
|------|---------|
| 服务框架 | Spring Boot 3.2 + Spring Cloud 2023 |
| 服务注册/配置 | Nacos |
| 网关 | Spring Cloud Gateway |
| 限流熔断 | Sentinel |
| 分布式锁/缓存 | Redis + Redisson |
| 消息队列 | RocketMQ |
| 分布式事务 | Seata (AT模式) |
| 文件存储 | MinIO |
| 数据库 | MySQL 8.0 + MyBatis-Plus |
| 认证授权 | Sa-Token |

## 🏗️ 服务架构

```
                    ┌─────────────┐
                    │   Client    │
                    └──────┬──────┘
                           │
                    ┌──────▼──────┐
                    │   Gateway   │ :8080
                    │ (bounty-gw) │
                    └──────┬──────┘
           ┌───────────────┼───────────────┐
           │               │               │
    ┌──────▼──────┐ ┌──────▼──────┐ ┌──────▼──────┐
    │ bounty-user │ │ bounty-task │ │bounty-wallet│
    │    :8081    │ │    :8082    │ │    :8083    │
    └──────┬──────┘ └──────┬──────┘ └──────┬──────┘
           │               │               │
           └───────────────┼───────────────┘
                           │
    ┌──────────────────────┼──────────────────────┐
    │                      │                      │
┌───▼───┐  ┌───────┐  ┌────▼────┐  ┌──────┐  ┌───▼───┐
│ MySQL │  │ Redis │  │RocketMQ │  │MinIO │  │ Seata │
└───────┘  └───────┘  └─────────┘  └──────┘  └───────┘
```

## 📦 模块说明

### 1. bounty-gateway (网关服务) - 端口 8080
- 统一入口，路由转发
- Sa-Token 鉴权拦截
- 请求日志记录

### 2. bounty-user (用户服务) - 端口 8081
- 用户注册/登录
- 用户信息管理
- 余额/信誉分管理
- Sa-Token 会话管理

### 3. bounty-task (任务服务) - 端口 8082
- 任务发布 (CRUD)
- **🔥 高并发抢单** (Redis Lua + Sentinel)
- 任务状态流转
- MinIO 图片上传
- RocketMQ 异步持久化
- Seata 分布式事务

### 4. bounty-wallet (钱包服务) - 端口 8083
- 余额冻结/解冻
- 资金托管
- 交易流水记录
- Seata 分布式事务

## 🚀 快速启动

### 1. 启动基础设施 (Docker)

```bash
# 启动 MySQL + Seata
cd mysql-docker
docker-compose up -d

# 启动 RocketMQ + MinIO
cd ../rocketmq-docker
docker-compose up -d

# 单独启动 Nacos, Redis, Sentinel (如果没有在docker-compose中)
# docker run -d --name nacos -p 8848:8848 nacos/nacos-server:v2.2.0
# docker run -d --name redis -p 6379:6379 redis
```

### 2. 初始化数据库

数据库会在 MySQL 容器首次启动时自动执行 `mysql-docker/init.sql`

如果需要手动执行:
```sql
source mysql-docker/init.sql
```

### 3. 启动微服务 (按顺序)

```bash
# 1. 网关服务
cd gateway-service && mvn spring-boot:run

# 2. 用户服务
cd user-service && mvn spring-boot:run

# 3. 任务服务
cd stock-service && mvn spring-boot:run

# 4. 钱包服务
cd order-service && mvn spring-boot:run
```

## 📡 API 接口

### 用户服务 (/user)
| 方法 | 路径 | 说明 | 需登录 |
|------|------|------|--------|
| POST | /user/register | 用户注册 | ❌ |
| POST | /user/login | 用户登录 | ❌ |
| GET | /user/info | 获取当前用户信息 | ✅ |
| GET | /user/{id} | 获取用户信息 | ❌ |
| POST | /user/logout | 登出 | ✅ |

### 任务服务 (/task)
| 方法 | 路径 | 说明 | 需登录 |
|------|------|------|--------|
| POST | /task/publish | 发布任务 | ✅ |
| POST | /task/{id}/uploadImage | 上传任务图片 | ✅ |
| **POST** | **/task/{id}/grab** | **🔥 抢单** | ✅ |
| POST | /task/{id}/submit | 提交完成 | ✅ |
| POST | /task/{id}/confirm | 验收通过 | ✅ |
| POST | /task/{id}/cancel | 取消任务 | ✅ |
| GET | /task/waiting | 待抢任务列表 | ❌ |
| GET | /task/{id} | 任务详情 | ❌ |
| GET | /task/my/published | 我发布的任务 | ✅ |
| GET | /task/my/grabbed | 我接的任务 | ✅ |

### 钱包服务 (/wallet)
| 方法 | 路径 | 说明 | 需登录 |
|------|------|------|--------|
| POST | /wallet/recharge | 充值 | ✅ |
| GET | /wallet/transactions | 交易记录 | ✅ |

## 🔥 核心亮点：高并发抢单

### 抢单流程
```
1. [Sentinel] 限流拦截，QPS 超限直接返回"太火爆了"
       ↓
2. [Redis Lua] 原子性检查任务状态，CAS 更新
       ↓
3. [RocketMQ] 发送异步消息
       ↓
4. [MySQL] 消费者持久化到数据库（最终一致性）
```

### Redis Lua 脚本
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
    return 0  -- 失败
end
```

## 💰 分布式事务：任务验收

```java
@PostMapping("/{taskId}/confirm")
@GlobalTransactional(name = "confirm-task-tx", rollbackFor = Exception.class)
public Map<String, Object> confirmTask(@PathVariable Long taskId) {
    // 1. 更新任务状态为"已完成" (bounty-task 数据库)
    taskService.confirmTask(taskId, publisherId);
    
    // 2. 调用钱包服务，将冻结资金打给猎人 (bounty-wallet 数据库)
    walletFeignClient.payToHunter(...);
    
    // 如果任何一步失败，Seata 自动回滚所有数据库操作 
}
```

## 📁 数据库设计

### user 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| username | VARCHAR(50) | 学号 |
| password | VARCHAR(100) | 密码 |
| balance | DECIMAL(10,2) | 可用余额 |
| frozen_balance | DECIMAL(10,2) | 冻结余额 |
| reputation_score | INT | 信誉分 (0-100) |

### task 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| publisher_id | BIGINT | 发布者 |
| hunter_id | BIGINT | 抢单者 |
| title | VARCHAR(100) | 标题 |
| bounty | DECIMAL(10,2) | 赏金 |
| status | INT | 状态 (0待抢/1进行中/2待验收/3已完成) |

### wallet_transaction 表
| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| user_id | BIGINT | 用户 |
| amount | DECIMAL(10,2) | 金额 |
| type | VARCHAR(30) | 类型 (DEPOSIT/EARN/REFUND) |
| task_id | BIGINT | 关联任务 |

## 🧪 测试示例

### 1. 注册用户
```bash
curl -X POST "http://localhost:8080/user/register" \
  -H "Content-Type: application/json" \
  -d '{"username":"test001","password":"123456","nickname":"测试用户"}'
```

### 2. 登录获取 Token
```bash
curl -X POST "http://localhost:8080/user/login?username=2021001&password=123456"
```

### 3. 发布任务 (带 Token)
```bash
curl -X POST "http://localhost:8080/task/publish" \
  -H "Content-Type: application/json" \
  -H "satoken: <your-token>" \
  -d '{
    "title": "帮我取快递",
    "description": "顺丰快递，在菜鸟驿站",
    "category": "DELIVERY",
    "bounty": 5.00,
    "location": "菜鸟驿站 -> 3号楼"
  }'
```

### 4. 抢单
```bash
curl -X POST "http://localhost:8080/task/1/grab" \
  -H "satoken: <hunter-token>"
```

## 📝 待扩展功能

- [ ] 实时通知 (WebSocket)
- [ ] 任务评价系统
- [ ] 搜索功能 (Elasticsearch)
- [ ] 数据统计仪表盘
- [ ] 管理后台

---

**Made with ❤️ for Campus**
