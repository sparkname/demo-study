# ⚠️ API 路径配置说明

## 实际 API 结构

根据网关配置 (`gateway-service/application.yml`)，实际的 API 路径**没有 `/api` 前缀**：

### ✅ 正确的 API 路径

```
基础URL: http://localhost:8080

用户服务: http://localhost:8080/user/**
任务服务: http://localhost:8080/task/**  
钱包服务: http://localhost:8080/wallet/**
```

### ❌ API文档中的路径（不正确）

```
基础URL: http://localhost:8080/api  ❌ 错误

用户服务: http://localhost:8080/api/user/**  ❌
任务服务: http://localhost:8080/api/task/**  ❌
钱包服务: http://localhost:8080/api/wallet/**  ❌
```

---

## 🔄 需要更新的地方

### 1. API文档需要更新

[API_DOCUMENTATION.md](API_DOCUMENTATION.md) 中所有接口路径需要去掉 `/api` 前缀

**示例更改：**
- `POST /api/auth/sms/send` → `POST /auth/sms/send`
- `GET /api/task/list` → `GET /task/list`
- `GET /api/user/profile` → `GET /user/profile`

### 2. 测试脚本已修正 ✅

已更新：
- `api-test.js` - 完整测试脚本
- `api-health-check.js` - 快速健康检查

---

## 🚀 现在可以运行测试

配置已修正，现在可以正常测试了：

```bash
# 快速健康检查
npm run health

# 完整测试
npm test
```

---

## 📋 实际可用的接口列表

基于网关配置，以下是实际的路由规则：

### 用户服务 (`/user/**`)
```
POST   /user/login           # 用户登录
GET    /user/profile         # 获取用户信息
PUT    /user/profile         # 修改用户信息
POST   /user/register        # 用户注册（如果有）
```

### 任务服务 (`/task/**`)
```
GET    /task/list            # 获取任务列表
GET    /task/{taskId}        # 获取任务详情
POST   /task/publish         # 发布任务
POST   /task/{taskId}/grab   # 抢单
POST   /task/{taskId}/cancel # 取消任务
```

### 钱包服务 (`/wallet/**`)
```
GET    /wallet/info          # 获取钱包信息
GET    /wallet/transactions  # 交易记录
POST   /wallet/withdraw      # 提现
```

---

## ⚠️ 注意事项

1. **没有独立的认证服务路由**
   - 登录/注册可能在用户服务中：`/user/login`
   - 或者需要在网关配置中添加认证服务路由

2. **消息、搜索、地图服务未配置**
   - 如果这些服务已实现，需要在网关中添加对应路由
   - 例如：
     ```yaml
     - id: bounty-message-route
       uri: lb://bounty-message
       predicates:
         - Path=/message/**
     ```

3. **建议统一规范**
   - 建议后端添加统一的 `/api` 前缀
   - 或者前端明确知道不使用 `/api` 前缀

---

## 🔧 如果想添加 /api 前缀

修改网关配置 `gateway-service/src/main/resources/application.yml`：

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: bounty-user-route
          uri: lb://bounty-user
          predicates:
            - Path=/api/user/**
          filters:
            - StripPrefix=1  # 去掉 /api 前缀再转发
```

这样就可以使用 `/api/user/**` 访问了。
