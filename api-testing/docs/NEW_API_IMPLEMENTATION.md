# 🎯 Uni-Bounty API 新增接口文档

## ✅ 已实现的新增接口

### 1️⃣ 用户资料管理

#### 获取用户资料
```
GET /user/profile
需要登录: ✅
描述: 获取当前登录用户的资料
```

**响应示例:**
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "id": 1,
    "username": "test_user",
    "nickname": "测试用户",
    "phone": "13800138000",
    "avatar": "http://...",
    "balance": 100.00,
    "reputationScore": 85
  }
}
```

#### 修改用户资料
```
PUT /user/profile
需要登录: ✅
描述: 修改当前用户的资料
```

**请求参数:**
```json
{
  "nickname": "新昵称",
  "avatar": "http://new-avatar-url",
  "phone": "13900139000"
}
```

---

### 2️⃣ 钱包信息查询

#### 获取钱包信息
```
GET /wallet/info
需要登录: ✅
描述: 获取当前用户的钱包统计信息
```

**响应示例:**
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "userId": 1,
    "totalIncome": 500.00,
    "totalExpense": 200.00,
    "transactionCount": 15
  }
}
```

---

### 3️⃣ 文件上传

#### 通用图片上传
```
POST /upload/image
需要登录: ✅
描述: 上传图片文件（支持jpg、png、gif等）
Content-Type: multipart/form-data
```

**请求参数:**
- `file`: 图片文件（最大5MB）

**响应示例:**
```json
{
  "code": 200,
  "msg": "上传成功",
  "data": {
    "url": "http://minio-server/bucket/image.jpg",
    "fileName": "image.jpg"
  }
}
```

---

### 4️⃣ 任务搜索

#### 搜索任务
```
GET /search/task
需要登录: ❌ (游客可访问)
描述: 根据关键词搜索任务
```

**请求参数:**
- `keyword`: 搜索关键词（必填）
- `current`: 当前页（默认1）
- `size`: 每页数量（默认10）
- `category`: 任务分类（可选）

**响应示例:**
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "records": [...],
    "total": 50,
    "pages": 5,
    "current": 1
  }
}
```

#### 获取热门搜索
```
GET /search/hot
需要登录: ❌ (游客可访问)
描述: 获取热门搜索关键词列表
```

**请求参数:**
- `limit`: 返回数量（默认10）

**响应示例:**
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": ["快递代拿", "外卖代取", "文档打印", ...]
}
```

#### 获取搜索历史
```
GET /search/history
需要登录: ✅
描述: 获取当前用户的搜索历史
```

**请求参数:**
- `limit`: 返回数量（默认10）

**响应示例:**
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": ["快递", "外卖", "打印", ...]
}
```

#### 清除搜索历史
```
DELETE /search/history
需要登录: ✅
描述: 清除当前用户的搜索历史
```

---

### 5️⃣ 订单管理

#### 获取我的订单列表
```
GET /order/my
需要登录: ✅
描述: 获取我的订单列表（发布的或接的）
```

**请求参数:**
- `current`: 当前页（默认1）
- `size`: 每页数量（默认10）
- `type`: 订单类型（published-我发布的, grabbed-我接的）
- `status`: 订单状态（可选）

**响应示例:**
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "records": [...],
    "total": 20,
    "pages": 2,
    "current": 1
  }
}
```

#### 获取订单详情
```
GET /order/{orderId}
需要登录: ✅
描述: 获取指定订单的详情
```

**响应示例:**
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "id": 1,
    "title": "帮拿快递",
    "status": "COMPLETED",
    ...
  }
}
```

#### 确认订单完成
```
POST /order/{orderId}/complete
需要登录: ✅
描述: 发布者确认订单完成
```

**请求参数:**
```json
{
  "comment": "完成得很好"
}
```

#### 评价订单
```
POST /order/{orderId}/review
需要登录: ✅
描述: 对已完成的订单进行评价
```

**请求参数:**
```json
{
  "rating": 5,
  "comment": "服务很好，五星好评！"
}
```

#### 取消订单
```
POST /order/{orderId}/cancel
需要登录: ✅
描述: 取消订单
```

---

### 6️⃣ 消息通知

#### 获取消息列表
```
GET /message/list
需要登录: ✅
描述: 获取当前用户的消息列表
```

**请求参数:**
- `isRead`: 是否已读（可选，true/false）

**响应示例:**
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "messages": [
      {
        "id": 1,
        "type": "TASK_GRABBED",
        "title": "您的任务已被接单",
        "content": "您发布的任务"帮拿快递"已被接单",
        "relatedId": 1,
        "isRead": false,
        "createTime": "2025-12-18T10:00:00"
      }
    ],
    "unreadCount": 5,
    "total": 10
  }
}
```

#### 标记消息为已读
```
POST /message/read
需要登录: ✅
描述: 标记消息为已读
```

**请求参数:**
```json
{
  "messageId": 1
}
```

或标记全部为已读:
```json
{
  "all": true
}
```

#### 删除消息
```
DELETE /message/{messageId}
需要登录: ✅
描述: 删除指定消息
```

#### 获取未读消息数量
```
GET /message/unread-count
需要登录: ✅
描述: 获取未读消息数量
```

**响应示例:**
```json
{
  "code": 200,
  "msg": "操作成功",
  "data": {
    "count": 5
  }
}
```

---

## 📊 接口统计

| 模块 | 新增接口数 | 状态 |
|------|-----------|------|
| 用户资料 | 2 | ✅ 已实现 |
| 钱包信息 | 1 | ✅ 已实现 |
| 文件上传 | 1 | ✅ 已实现 |
| 任务搜索 | 4 | ✅ 已实现 |
| 订单管理 | 5 | ✅ 已实现 |
| 消息通知 | 4 | ✅ 已实现 |
| **总计** | **17** | **✅** |

---

## ⚠️ 未实现的接口（需要额外开发）

以下接口由于需要第三方服务支持或复杂业务逻辑，暂未实现：

### 认证模块
- ❌ `POST /auth/sms/send` - 发送验证码（需要短信服务）
- ❌ `POST /auth/login` - 手机号验证码登录（需要短信服务）

### 地图模块
- ❌ `GET /map/geocode` - 地理编码（需要地图API服务）
- ❌ `GET /map/reverse-geocode` - 逆地理编码（需要地图API服务）

---

## 🗄️ 数据库更新

需要执行以下SQL创建消息表：

```bash
# 进入MySQL容器
docker exec -it mysql-container bash

# 登录MySQL
mysql -u root -p123456

# 切换到数据库
use bounty_db;

# 执行建表语句
source /docker-entrypoint-initdb.d/message_table.sql
```

或手动执行 `mysql-docker/message_table.sql` 文件中的SQL语句。

---

## 🔄 重启服务

修改后需要重启以下服务：

1. **gateway-service** (端口 8080)
2. **user-service** (端口 8081)
3. **stock-service** (端口 8082)
4. **order-service** (端口 8083)

在 IDEA 中停止这些服务，然后重新启动它们。

---

## 🧪 测试建议

1. **用户资料管理**
   - 测试获取和修改用户资料
   - 测试手机号唯一性验证

2. **搜索功能**
   - 测试关键词搜索
   - 测试热搜榜更新
   - 测试搜索历史记录

3. **订单管理**
   - 测试订单列表筛选
   - 测试订单状态流转
   - 测试评价功能

4. **消息通知**
   - 测试消息列表查询
   - 测试已读/未读状态
   - 测试消息删除

5. **文件上传**
   - 测试图片上传
   - 测试文件大小限制
   - 测试文件类型验证
