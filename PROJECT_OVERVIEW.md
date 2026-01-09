# 🎯 Uni-Bounty 校园众包平台 - 项目总览

> **项目定位**：基于 **Spring Cloud Alibaba** 微服务架构的高并发校园任务即时抢单平台
> **更新时间**：2025年12月31日

---

## 📋 项目简介

**Uni-Bounty** 是一个专为校园场景设计的众包任务平台，学生可以发布悬赏任务（如代取快递、代打印、代跑腿等），其他同学可以抢单完成任务赚取赏金。项目采用前后端分离架构，后端基于微服务设计，支持高并发抢单场景。

### 🎬 核心业务流程
```
发布任务 → 资金冻结 → 🔥高并发抢单 → 任务履约 → 验收确认 → 资金结算
```

---

## 🏗️ 系统架构

### 整体架构图
```
                        ┌─────────────────┐
                        │   👤 用户端     │
                        │  (Vue3 + Vant)  │
                        └────────┬────────┘
                                 │ HTTP
                        ┌────────▼────────┐
                        │  🚪 API网关     │  :8080
                        │  (Spring Cloud  │
                        │    Gateway)     │
                        └────────┬────────┘
           ┌─────────────────────┼─────────────────────┐
           │                     │                     │
    ┌──────▼──────┐      ┌──────▼──────┐      ┌──────▼──────┐
    │  👤 用户服务 │      │  📋 任务服务 │      │  💰 钱包服务 │
    │  user-service│      │ stock-service│      │order-service│
    │    :8081    │      │    :8082     │      │    :8083    │
    └──────┬──────┘      └──────┬──────┘      └──────┬──────┘
           │                     │                     │
           └─────────────────────┼─────────────────────┘
                                 │
    ┌────────────────────────────┼────────────────────────────┐
    │                            │                            │
┌───▼───┐ ┌───────┐ ┌───────┐ ┌──▼──┐ ┌───────┐ ┌─────┐ ┌────▼───┐
│ MySQL │ │ Redis │ │ Nacos │ │ MQ  │ │ MinIO │ │Seata│ │Sentinel│
│  DB   │ │ Cache │ │Config │ │     │ │ Files │ │ TX  │ │Limit   │
└───────┘ └───────┘ └───────┘ └─────┘ └───────┘ └─────┘ └────────┘
```

### 技术栈详览

| 层级 | 技术选型 | 版本 | 说明 |
|------|---------|------|------|
| **前端框架** | Vue 3 + Vite | 3.4 / 5.0 | 响应式框架 + 现代构建工具 |
| **UI组件库** | Vant 4 | 4.8 | 移动端UI组件库 |
| **状态管理** | Pinia | 2.1 | Vue 3官方状态管理 |
| **后端框架** | Spring Boot 3 | 3.2 | 微服务基础框架 |
| **微服务套件** | Spring Cloud 2023 | - | 微服务全家桶 |
| **服务注册/配置** | Nacos | 2.x | 服务发现与配置中心 |
| **API网关** | Spring Cloud Gateway | - | 统一入口与路由 |
| **限流熔断** | Sentinel | - | 流量防护 |
| **分布式缓存/锁** | Redis + Redisson | - | 高性能缓存与分布式锁 |
| **消息队列** | RocketMQ | - | 异步削峰 |
| **分布式事务** | Seata (AT模式) | - | 跨服务事务一致性 |
| **文件存储** | MinIO | - | 对象存储服务 |
| **数据库** | MySQL 8.0 | 8.0 | 关系型数据库 |
| **ORM框架** | MyBatis-Plus | - | 增强型ORM |
| **认证授权** | Sa-Token | - | 轻量级权限框架 |

---

## 📦 模块详解

### 🔷 后端微服务

#### 1. gateway-service (网关服务) - 端口 8080
```
📁 gateway-service/
├── src/main/java/com/lin/gatewayservice/
│   └── GatewayServiceApplication.java
└── src/main/resources/
    └── application.yml  -- 路由配置
```

**核心功能**：
- ✅ 统一入口，路由转发
- ✅ Sa-Token 鉴权拦截
- ✅ 跨域处理 (CORS)
- ✅ 请求日志记录

---

#### 2. user-service (用户服务) - 端口 8081
```
📁 user-service/src/main/java/com/lin/userservice/
├── controller/
│   └── UserController.java    -- 用户接口
├── entity/
│   └── User.java              -- 用户实体
├── dto/
│   ├── LoginRequest.java      -- 登录请求
│   └── RegisterRequest.java   -- 注册请求
├── mapper/
│   └── UserMapper.java        -- 数据访问
├── config/
│   └── SaTokenConfig.java     -- 认证配置
└── util/
    └── StpInterfaceImpl.java  -- Sa-Token实现
```

**核心功能**：
- ✅ 用户注册/登录
- ✅ 用户信息管理（头像、昵称等）
- ✅ 余额/信用分管理
- ✅ Sa-Token 会话管理
- ✅ 新用户注册送初始余额

**API 接口**：
| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| POST | `/user/register` | 用户注册 | ❌ |
| POST | `/user/login` | 用户登录 | ❌ |
| GET | `/user/info` | 获取当前用户信息 | ✅ |
| GET | `/user/{id}` | 获取指定用户信息 | ❌ |
| POST | `/user/logout` | 登出 | ✅ |

---

#### 3. stock-service (任务服务) - 端口 8082
```
📁 stock-service/src/main/java/com/lin/stockservice/
├── controller/
│   ├── TaskController.java      -- 任务接口
│   ├── FileController.java      -- 文件上传
│   ├── MessageController.java   -- 消息通知
│   └── PrivateMsgController.java-- 私聊消息
├── entity/
│   ├── Task.java                -- 任务实体
│   ├── Message.java             -- 消息实体
│   ├── PrivateMessage.java      -- 私聊实体
│   └── TaskReview.java          -- 评价实体
├── service/
│   ├── TaskService.java         -- 任务业务逻辑
│   └── MessageService.java      -- 消息业务逻辑
├── feign/
│   └── WalletFeignClient.java   -- 钱包服务调用
├── config/
│   ├── MinioConfig.java         -- MinIO配置
│   ├── RocketMQConfig.java      -- 消息队列配置
│   └── SentinelConfig.java      -- 限流配置
└── listener/
    └── TaskGrabListener.java    -- 抢单消息消费者
```

**核心功能**：
- ✅ 任务发布/查询/删除
- ✅ **🔥 高并发抢单** (Redis Lua + Sentinel限流)
- ✅ 任务状态流转（待抢→进行中→待验收→已完成）
- ✅ MinIO 图片上传
- ✅ RocketMQ 异步持久化
- ✅ Seata 分布式事务
- ✅ 消息通知系统
- ✅ 用户间私聊功能

**任务状态定义**：
| 状态码 | 状态名 | 说明 |
|--------|--------|------|
| 0 | WAITING | 待抢单 |
| 1 | IN_PROGRESS | 进行中 |
| 2 | PENDING_REVIEW | 待验收 |
| 3 | COMPLETED | 已完成 |
| 4 | CANCELLED | 已取消 |
| -1 | CLOSED | 已关闭 |

**API 接口**：
| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| POST | `/task/publish` | 发布任务 | ✅ |
| POST | `/task/{id}/uploadImage` | 上传任务图片 | ✅ |
| **POST** | `/task/{id}/grab` | **🔥 抢单** | ✅ |
| POST | `/task/{id}/submit` | 提交完成 | ✅ |
| POST | `/task/{id}/confirm` | 验收通过 | ✅ |
| POST | `/task/{id}/cancel` | 取消任务 | ✅ |
| GET | `/task/waiting` | 待抢任务列表 | ❌ |
| GET | `/task/{id}` | 任务详情 | ❌ |
| GET | `/task/my/published` | 我发布的任务 | ✅ |
| GET | `/task/my/grabbed` | 我接的任务 | ✅ |

---

#### 4. order-service (钱包服务) - 端口 8083
```
📁 order-service/src/main/java/com/lin/orderservice/
├── controller/
│   └── WalletController.java    -- 钱包接口
├── entity/
│   └── WalletTransaction.java   -- 交易记录实体
├── service/
│   └── WalletService.java       -- 钱包业务逻辑
├── mapper/
│   └── TransactionMapper.java   -- 数据访问
└── feign/
    └── UserFeignClient.java     -- 用户服务调用
```

**核心功能**：
- ✅ 余额充值
- ✅ 余额冻结/解冻（任务托管）
- ✅ 资金结算（任务完成后支付赏金）
- ✅ 交易流水记录
- ✅ Seata 分布式事务支持

**交易类型**：
| 类型 | 说明 |
|------|------|
| RECHARGE | 充值 |
| WITHDRAW | 提现 |
| DEPOSIT | 托管冻结（发布任务时） |
| RELEASE | 托管释放（取消任务时） |
| EARN | 赚取入账（完成任务时） |
| REFUND | 退款 |

**API 接口**：
| 方法 | 路径 | 说明 | 鉴权 |
|------|------|------|------|
| POST | `/wallet/recharge` | 充值 | ✅ |
| GET | `/wallet/transactions` | 交易记录 | ✅ |

---

### 🔶 前端应用 (Vue 3)

```
📁 uni-bounty-frontend/src/
├── api/                     -- API 请求封装
│   ├── request.js           -- Axios 配置
│   ├── user.js              -- 用户相关API
│   ├── task.js              -- 任务相关API
│   ├── wallet.js            -- 钱包相关API
│   ├── message.js           -- 消息相关API
│   ├── order.js             -- 订单相关API
│   └── upload.js            -- 文件上传API
├── views/                   -- 页面组件
│   ├── Login/               -- 登录页
│   ├── TaskHall/            -- 任务大厅（首页）
│   ├── TaskDetail/          -- 任务详情
│   ├── Publish/             -- 发布任务
│   ├── Orders/              -- 我的订单
│   ├── Profile/             -- 个人中心
│   ├── Wallet/              -- 我的钱包
│   ├── Messages/            -- 消息中心
│   ├── Chat/                -- 私聊对话
│   ├── Search/              -- 搜索页面
│   └── ...
├── components/              -- 公共组件
├── stores/                  -- Pinia 状态管理
├── router/                  -- Vue Router 路由配置
├── styles/                  -- 全局样式
├── utils/                   -- 工具函数
└── assets/                  -- 静态资源
```

**前端特色**：
- 🎨 iOS 风格 UI 设计（玻璃态效果）
- 🌈 现代渐变色彩系统
- ✨ 平滑动画与微交互
- 📱 移动端 H5 适配（px to viewport）
- 🔔 自定义通知组件

---

## 🗄️ 数据库设计

### ER 关系图
```
┌─────────────┐       ┌─────────────┐       ┌──────────────────┐
│    user     │       │    task     │       │ wallet_transaction│
├─────────────┤       ├─────────────┤       ├──────────────────┤
│ id          │◄──┬───│ publisher_id│       │ id               │
│ username    │   │   │ hunter_id   │───┐   │ user_id          │
│ password    │   │   │ title       │   │   │ amount           │
│ nickname    │   │   │ description │   │   │ type             │
│ balance     │   │   │ bounty      │   │   │ task_id          │
│ frozen_bal  │   │   │ status      │   │   │ balance_before   │
│ reputation  │   │   │ category    │   │   │ balance_after    │
└─────────────┘   │   │ deadline    │   │   │ description      │
                  │   └─────────────┘   │   │ create_time      │
                  │                     │   └──────────────────┘
                  │   ┌─────────────┐   │
                  │   │ task_review │   │   ┌─────────────────┐
                  │   ├─────────────┤   │   │ private_message │
                  ├───│ reviewer_id │   │   ├─────────────────┤
                  │   │ target_id   │───┘   │ from_user_id    │
                  │   │ task_id     │       │ to_user_id      │
                  │   │ score       │       │ content         │
                  │   │ content     │       │ task_id         │
                  │   └─────────────┘       │ is_read         │
                  │                         └─────────────────┘
                  │   ┌─────────────┐
                  │   │   message   │
                  │   ├─────────────┤
                  └───│ user_id     │
                      │ type        │
                      │ title       │
                      │ content     │
                      │ is_read     │
                      └─────────────┘
```

### 数据表清单
| 表名 | 说明 | 所属服务 |
|------|------|----------|
| `user` | 用户表 | user-service |
| `task` | 任务表 | stock-service |
| `wallet_transaction` | 钱包交易记录 | order-service |
| `message` | 消息通知 | stock-service |
| `private_message` | 私聊消息 | stock-service |
| `task_review` | 任务评价 | stock-service |
| `task_status_log` | 任务状态变更日志 | stock-service |
| `message_consume_record` | 消息消费去重 | stock-service |
| `undo_log` | Seata 分布式事务 | 公共 |

---

## 🔥 核心亮点

### 1. 高并发抢单设计

```
请求流入 → Sentinel限流 → Redis Lua原子操作 → RocketMQ异步持久化 → MySQL
         (QPS限制)      (CAS抢单)          (削峰填谷)        (最终一致)
```

**Redis Lua 抢单脚本**：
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

### 2. 分布式事务保障

任务验收时涉及跨服务操作，使用 Seata AT 模式保证事务一致性：
```java
@GlobalTransactional(name = "confirm-task-tx", rollbackFor = Exception.class)
public void confirmTask(Long taskId) {
    // 1. stock-service: 更新任务状态为"已完成"
    taskService.confirmTask(taskId, publisherId);
    
    // 2. order-service: 将冻结资金打给猎人
    walletFeignClient.payToHunter(...);
    
    // 任何一步失败，Seata 自动回滚所有数据库操作
}
```

### 3. 异步消息通知

任务状态变更时通过 RocketMQ 发送消息，消费者处理后生成用户通知：
- 任务被抢单 → 通知发布者
- 任务提交完成 → 通知发布者验收
- 任务验收通过 → 通知猎人收款

---

## 🚀 快速启动

### 1. 启动基础设施
```bash
# MySQL + Seata
cd mysql-docker && docker-compose up -d

# RocketMQ + MinIO (可选)
cd rocketmq-docker && docker-compose up -d

# 确保 Nacos、Redis 已启动
```

### 2. 启动后端服务（按顺序）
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

### 3. 启动前端
```bash
cd uni-bounty-frontend
npm install
npm run dev
```

---

## 📁 项目目录结构

```
📁 demo-study/
├── 📁 gateway-service/      -- API网关服务
├── 📁 user-service/         -- 用户服务
├── 📁 stock-service/        -- 任务服务（核心业务）
├── 📁 order-service/        -- 钱包服务
├── 📁 uni-bounty-frontend/  -- Vue3 前端应用
├── 📁 mysql-docker/         -- MySQL + Seata Docker配置
│   └── init.sql             -- 数据库初始化脚本
├── 📁 rocketmq-docker/      -- RocketMQ Docker配置
├── 📁 nacos-config/         -- Nacos 配置文件
├── 📁 api-testing/          -- API 测试脚本
├── 📁 API/                   -- API 文档
├── 📜 README.md             -- 项目说明
├── 📜 TEST_GUIDE.md         -- 测试指南
├── 📜 FIX_REDIS.md          -- Redis 问题修复说明
├── 📜 pom.xml               -- 父级 Maven 配置
└── 📜 start-infra.bat       -- 基础设施启动脚本
```

---

## 📝 待扩展功能

- [ ] 实时通知 (WebSocket)
- [ ] 搜索功能 (Elasticsearch)
- [ ] 数据统计仪表盘
- [ ] 管理后台
- [ ] 任务推荐算法
- [ ] 用户画像与标签系统

---

## 👥 测试账号

| 用户名 | 密码 | 角色 | 初始余额 |
|--------|------|------|----------|
| 2021001 | 123456 | 学生（张三） | 500.00 |
| 2021002 | 123456 | 学生（李四） | 300.00 |
| 2021003 | 123456 | 学生（王五） | 1000.00 |
| 2021004 | 123456 | 学生（赵六） | 200.00 |
| admin | admin123 | 管理员 | 0.00 |

---

**Made with ❤️ for Campus Crowdsourcing**
