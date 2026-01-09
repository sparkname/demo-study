# Uni-Bounty 前端 API 文档

## 📋 文档版本
- **版本**: v1.0.0
- **更新日期**: 2025-12-16
- **维护团队**: Uni-Bounty Backend Team

---

## 🌐 基础信息

### Base URL
```
开发环境: http://localhost:8080/api
测试环境: http://test-api.unibounty.com/api
生产环境: https://api.unibounty.com/api
```

### 请求头规范
所有请求必须包含以下 Header：

```http
Content-Type: application/json
Authorization: Bearer {token}  # 需要登录的接口必传
X-Device-Id: {设备唯一标识}
X-App-Version: {前端版本号}
```

### 通用响应格式

#### 成功响应
```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "timestamp": 1702713600000
}
```

#### 失败响应
```json
{
  "code": 400,
  "message": "请求参数错误",
  "data": null,
  "timestamp": 1702713600000
}
```

### 状态码说明

| Code | 说明 | 前端处理建议 |
|------|------|-------------|
| 200 | 成功 | 正常处理 |
| 400 | 请求参数错误 | Toast 提示错误信息 |
| 401 | 未登录或 Token 过期 | 跳转登录页 |
| 403 | 无权限访问 | Toast 提示 + 返回上一页 |
| 404 | 资源不存在 | Toast 提示"任务已下架" |
| 429 | 请求过于频繁（限流） | Toast 提示"手速太快啦，稍后再试" |
| 500 | 服务器错误 | Toast 提示"服务器开小差了" |

---

## 🔐 1. 用户认证模块

### 1.1 发送验证码
**接口**: `POST /auth/sms/send`

**说明**: 发送手机验证码，用于登录或绑定手机号

**请求参数**:
```json
{
  "phone": "13800138000",
  "type": "LOGIN"  // LOGIN-登录 | BIND-绑定手机号
}
```

**响应**:
```json
{
  "code": 200,
  "message": "验证码已发送",
  "data": {
    "expireTime": 300  // 过期时间(秒)
  }
}
```

**前端交互提示**:
- 发送成功后按钮倒计时 60 秒禁用
- 显示"验证码已发送至 138****8000"

---

### 1.2 手机号登录
**接口**: `POST /auth/login`

**请求参数**:
```json
{
  "phone": "13800138000",
  "code": "123456"
}
```

**响应**:
```json
{
  "code": 200,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "userId": "1001",
    "userInfo": {
      "nickname": "追风少年",
      "avatar": "https://cdn.unibounty.com/avatar/1001.jpg",
      "phone": "138****8000",
      "school": "清华大学",
      "campus": "紫荆公寓",
      "creditScore": 98.5  // 信誉分
    }
  }
}
```

**前端存储**:
```javascript
// 登录成功后处理
localStorage.setItem('token', data.token);
localStorage.setItem('userInfo', JSON.stringify(data.userInfo));
```

---

### 1.3 获取用户信息
**接口**: `GET /user/profile`

**说明**: 获取当前登录用户的详细信息

**响应**:
```json
{
  "code": 200,
  "data": {
    "userId": "1001",
    "nickname": "追风少年",
    "avatar": "https://cdn.unibounty.com/avatar/1001.jpg",
    "phone": "138****8000",
    "school": "清华大学",
    "campus": "紫荆公寓",
    "creditScore": 98.5,
    "balance": 156.80,  // 账户余额
    "publishCount": 23,  // 发布任务数
    "receiveCount": 45,  // 接单数
    "completeRate": 95.6,  // 完成率(%)
    "isVerified": true  // 是否实名认证
  }
}
```

---

### 1.4 修改用户信息
**接口**: `PUT /user/profile`

**请求参数**:
```json
{
  "nickname": "新昵称",
  "avatar": "https://cdn.unibounty.com/avatar/new.jpg",
  "campus": "学研大厦"
}
```

---

## 📦 2. 任务大厅模块

### 2.1 获取任务列表
**接口**: `GET /task/list`

**说明**: 任务大厅首页，支持分页、筛选、排序

**请求参数**:
```
?page=1              # 页码，从1开始
&pageSize=20         # 每页数量
&sortBy=createTime   # 排序字段: createTime-最新发布 | bounty-赏金最高 | distance-距离最近
&category=ALL        # 分类: ALL-全部 | EXPRESS-快递代取 | FOOD-代买食堂 | ERRAND-跑腿
&campus=紫荆公寓      # 校区筛选
&status=OPEN         # 状态: OPEN-招募中 | GRABBED-已接单 | COMPLETED-已完成
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "total": 156,
    "page": 1,
    "pageSize": 20,
    "list": [
      {
        "taskId": "T20251216001",
        "title": "帮拿韵达快递",
        "category": "EXPRESS",
        "categoryName": "快递代取",
        "bounty": 5.00,
        "status": "OPEN",
        "publishTime": "2025-12-16T10:30:00",
        "publishTimeText": "3分钟前",
        "distance": 320,  // 距离(米)
        "distanceText": "距你 320m",
        "publisher": {
          "userId": "1002",
          "nickname": "午后阳光",
          "avatar": "https://cdn.unibounty.com/avatar/1002.jpg",
          "creditScore": 95.0
        },
        "tags": ["#女寝需送上楼", "#急单"],
        "images": ["https://cdn.unibounty.com/task/T20251216001_1.jpg"],
        "viewCount": 42  // 浏览次数
      }
      // ... 更多任务
    ]
  }
}
```

**前端渲染提示**:
- 使用虚拟滚动（Virtual Scroller）优化长列表性能
- 赏金数字要大且醒目，使用 `DIN Condensed` 字体
- 距离使用 GPS 定位计算，需申请定位权限

---

### 2.2 获取任务详情
**接口**: `GET /task/{taskId}`

**说明**: 任务详情页，用户点击卡片后进入

**响应**:
```json
{
  "code": 200,
  "data": {
    "taskId": "T20251216001",
    "title": "帮拿韵达快递",
    "description": "取件码：8-8-808，放在菜鸟驿站门口左侧货架第三层",
    "category": "EXPRESS",
    "categoryName": "快递代取",
    "bounty": 5.00,
    "status": "OPEN",  // OPEN-招募中 | GRABBED-已接单 | IN_PROGRESS-进行中 | COMPLETED-已完成 | CANCELLED-已取消
    "publishTime": "2025-12-16T10:30:00",
    "expireTime": "2025-12-16T18:00:00",
    "publisher": {
      "userId": "1002",
      "nickname": "午后阳光",
      "avatar": "https://cdn.unibounty.com/avatar/1002.jpg",
      "creditScore": 95.0,
      "publishCount": 12,
      "completeRate": 91.6
    },
    "location": {
      "startPoint": {
        "name": "菜鸟驿站(紫荆店)",
        "address": "清华大学紫荆公寓11号楼东侧",
        "latitude": 39.9990,
        "longitude": 116.3266
      },
      "endPoint": {
        "name": "紫荆13号楼宿舍",
        "address": "清华大学紫荆13号楼424室",
        "latitude": 39.9995,
        "longitude": 116.3270
      },
      "distance": 320  // 米
    },
    "images": [
      "https://cdn.unibounty.com/task/T20251216001_1.jpg",
      "https://cdn.unibounty.com/task/T20251216001_2.jpg"
    ],
    "tags": ["#女寝需送上楼", "#急单"],
    "viewCount": 58,
    "grabCount": 3,  // 已有多少人尝试抢单(可能失败)
    "canGrab": true,  // 当前用户是否可以抢单
    "cannotGrabReason": ""  // 不能抢单的原因: "已抢过" | "自己发布的" | "信誉分不足"
  }
}
```

**前端交互重点**:
- 地图展示使用**静态截图**而非动态地图，避免卡顿
- "立即抢单"按钮需要呼吸动画吸引注意力
- 信誉分用五角星展示，小于 60 分显示红色警告

---

### 2.3 抢单
**接口**: `POST /task/{taskId}/grab`

**说明**: 核心接口！用户点击"立即抢单"调用，支持 Sentinel 限流

**响应 - 成功**:
```json
{
  "code": 200,
  "message": "抢单成功！",
  "data": {
    "orderId": "O20251216001",
    "taskId": "T20251216001",
    "bounty": 5.00,
    "grabTime": "2025-12-16T10:35:22"
  }
}
```

**响应 - 失败**:
```json
{
  "code": 429,
  "message": "当前抢单人数过多，请稍后重试"
}
```

或

```json
{
  "code": 400,
  "message": "任务已被抢走"
}
```

**前端处理流程** (参考白皮书中的伪代码):

```javascript
async function handleGrab(taskId) {
  // 1. 立即禁用按钮，防止重复点击
  isLoading.value = true;
  buttonDisabled.value = true;
  buttonText.value = '抢单中...';
  
  // 2. 触感反馈 (PWA 支持的话)
  if (navigator.vibrate) {
    navigator.vibrate(50);
  }
  
  try {
    const res = await axios.post(`/task/${taskId}/grab`);
    
    if (res.data.code === 200) {
      // 3. 播放成功动画 (金币掉落/烟花)
      showSuccessAnimation();
      
      // 4. Toast 提示
      Toast.success('恭喜！抢单成功 🎉');
      
      // 5. 1秒后跳转到"进行中"页面
      setTimeout(() => {
        router.push(`/order/${res.data.data.orderId}`);
      }, 1000);
      
    } else if (res.data.code === 429) {
      // Sentinel 限流
      Toast.fail('当前抢单人数过多，请重试');
      buttonText.value = '重新抢单';
      
    } else {
      // 其他失败情况
      Toast.fail(res.data.message || '手慢了，已被抢走');
      buttonText.value = '已被抢';
      buttonColor.value = 'gray';
    }
    
  } catch (error) {
    Toast.fail('网络开小差了，请检查连接');
    buttonText.value = '重新抢单';
    
  } finally {
    isLoading.value = false;
    // 注意：不要立即解除禁用，防止连续点击
    setTimeout(() => {
      buttonDisabled.value = false;
    }, 1500);
  }
}
```

**防抖策略**:
- 点击后 1.5 秒内禁用按钮
- 后端 Sentinel 配置：1秒内单个任务最多 20 次请求

---

### 2.4 发布任务
**接口**: `POST /task/publish`

**请求参数**:
```json
{
  "title": "帮拿韵达快递",
  "description": "取件码：8-8-808，放在菜鸟驿站...",
  "category": "EXPRESS",
  "bounty": 5.00,
  "startPoint": {
    "name": "菜鸟驿站",
    "address": "清华大学紫荆公寓11号楼东侧",
    "latitude": 39.9990,
    "longitude": 116.3266
  },
  "endPoint": {
    "name": "紫荆13号楼",
    "address": "清华大学紫荆13号楼424室",
    "latitude": 39.9995,
    "longitude": 116.3270
  },
  "images": [
    "https://cdn.unibounty.com/task/upload/temp_1.jpg"
  ],
  "tags": ["女寝需送上楼", "急单"],
  "expireTime": "2025-12-16T18:00:00"  // 任务截止时间
}
```

**响应**:
```json
{
  "code": 200,
  "message": "发布成功",
  "data": {
    "taskId": "T20251216001"
  }
}
```

**前端交互优化**:
- 支持智能识别：粘贴"韵达快递 取件码 8-8-808"自动填充
- 图片上传显示实时进度条（Mock 进度更流畅）
- 赏金输入提供滑块 + 快捷按钮（+1元，+2元）

---

### 2.5 取消任务
**接口**: `POST /task/{taskId}/cancel`

**说明**: 发布者取消未被接的任务

**响应**:
```json
{
  "code": 200,
  "message": "任务已取消"
}
```

**注意**: 任务被接单后不可取消，只能联系客服

---

## 📋 3. 订单管理模块

### 3.1 我的订单列表
**接口**: `GET /order/my`

**请求参数**:
```
?type=RECEIVED     # PUBLISHED-我发布的 | RECEIVED-我接的
&status=IN_PROGRESS  # IN_PROGRESS-进行中 | COMPLETED-已完成 | CANCELLED-已取消
&page=1
&pageSize=20
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "total": 12,
    "list": [
      {
        "orderId": "O20251216001",
        "taskId": "T20251216001",
        "title": "帮拿韵达快递",
        "bounty": 5.00,
        "status": "IN_PROGRESS",
        "statusText": "进行中",
        "role": "RECEIVER",  // PUBLISHER-发布者 | RECEIVER-接单者
        "counterpart": {  // 对方信息
          "userId": "1002",
          "nickname": "午后阳光",
          "avatar": "https://cdn.unibounty.com/avatar/1002.jpg"
        },
        "createTime": "2025-12-16T10:35:22",
        "updateTime": "2025-12-16T10:40:00"
      }
    ]
  }
}
```

---

### 3.2 订单详情
**接口**: `GET /order/{orderId}`

**响应**:
```json
{
  "code": 200,
  "data": {
    "orderId": "O20251216001",
    "taskId": "T20251216001",
    "title": "帮拿韵达快递",
    "description": "取件码：8-8-808...",
    "bounty": 5.00,
    "status": "IN_PROGRESS",
    "publisher": {
      "userId": "1002",
      "nickname": "午后阳光",
      "avatar": "https://cdn.unibounty.com/avatar/1002.jpg",
      "phone": "138****8000"  // 进行中状态才显示手机号
    },
    "receiver": {
      "userId": "1001",
      "nickname": "追风少年",
      "avatar": "https://cdn.unibounty.com/avatar/1001.jpg",
      "phone": "139****9999"
    },
    "timeline": [
      {
        "type": "PUBLISHED",
        "title": "任务发布",
        "time": "2025-12-16T10:30:00"
      },
      {
        "type": "GRABBED",
        "title": "任务被接",
        "time": "2025-12-16T10:35:22"
      },
      {
        "type": "IN_PROGRESS",
        "title": "正在进行",
        "time": "2025-12-16T10:40:00",
        "current": true
      }
    ],
    "chatRoomId": "CHAT_O20251216001"  // 聊天室 ID
  }
}
```

**前端展示**:
- 使用 Steps 组件展示订单时间线
- 底部固定"联系对方"和"完成任务"按钮

---

### 3.3 确认完成
**接口**: `POST /order/{orderId}/complete`

**说明**: 接单者送达后点击"完成任务"，发布者点击"确认收货"

**请求参数**:
```json
{
  "role": "RECEIVER",  // RECEIVER-接单者完成 | PUBLISHER-发布者确认
  "images": [  // 完成凭证照片（可选）
    "https://cdn.unibounty.com/order/proof_1.jpg"
  ]
}
```

**响应**:
```json
{
  "code": 200,
  "message": "任务已完成，赏金已到账",
  "data": {
    "orderId": "O20251216001",
    "bounty": 5.00,
    "balance": 161.80  // 当前余额
  }
}
```

---

### 3.4 评价订单
**接口**: `POST /order/{orderId}/review`

**请求参数**:
```json
{
  "score": 5,  // 1-5星
  "content": "很快送到，态度好！",
  "tags": ["快速", "友好"]  // 预设标签
}
```

---

## 💬 4. 消息通知模块

### 4.1 获取消息列表
**接口**: `GET /message/list`

**请求参数**:
```
?type=SYSTEM  # SYSTEM-系统通知 | TASK-任务相关 | ORDER-订单相关
&page=1
&pageSize=20
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "unreadCount": 5,  // 未读数量
    "list": [
      {
        "messageId": "M001",
        "type": "TASK",
        "title": "你的任务被接单啦",
        "content": "用户【追风少年】接了你发布的【帮拿韵达快递】",
        "isRead": false,
        "createTime": "2025-12-16T10:35:22",
        "data": {  // 跳转数据
          "taskId": "T20251216001",
          "orderId": "O20251216001"
        }
      }
    ]
  }
}
```

---

### 4.2 标记已读
**接口**: `POST /message/read`

**请求参数**:
```json
{
  "messageIds": ["M001", "M002"]  // 批量标记
}
```

---

## 💰 5. 钱包模块

### 5.1 获取钱包信息
**接口**: `GET /wallet/info`

**响应**:
```json
{
  "code": 200,
  "data": {
    "balance": 156.80,
    "frozenBalance": 10.00,  // 冻结金额（任务保证金）
    "totalIncome": 2345.60,  // 累计收入
    "totalExpense": 1189.80,  // 累计支出
    "canWithdraw": 146.80  // 可提现金额
  }
}
```

---

### 5.2 提现
**接口**: `POST /wallet/withdraw`

**请求参数**:
```json
{
  "amount": 100.00,
  "withdrawType": "ALIPAY",  // ALIPAY-支付宝 | WECHAT-微信
  "account": "user@example.com"
}
```

---

### 5.3 交易记录
**接口**: `GET /wallet/transactions`

**响应**:
```json
{
  "code": 200,
  "data": {
    "list": [
      {
        "transactionId": "TX001",
        "type": "INCOME",  // INCOME-收入 | EXPENSE-支出
        "amount": 5.00,
        "title": "完成任务【帮拿韵达快递】",
        "createTime": "2025-12-16T11:00:00",
        "balance": 156.80  // 交易后余额
      }
    ]
  }
}
```

---

## 🔍 6. 搜索模块

### 6.1 搜索任务
**接口**: `GET /search/task`

**请求参数**:
```
?keyword=快递      # 搜索关键词
&category=EXPRESS # 分类筛选
&minBounty=5      # 最低赏金
&maxBounty=20     # 最高赏金
&campus=紫荆公寓   # 校区
```

---

### 6.2 热门搜索
**接口**: `GET /search/hot`

**响应**:
```json
{
  "code": 200,
  "data": [
    "快递代取",
    "食堂代买",
    "打印文件",
    "跑腿"
  ]
}
```

---

## 📤 7. 文件上传

### 7.1 图片上传
**接口**: `POST /upload/image`

**说明**: 支持任务图片、头像、凭证照片上传

**请求**: `multipart/form-data`

```
file: [图片文件]
type: TASK  # TASK-任务图片 | AVATAR-头像 | PROOF-凭证
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "url": "https://cdn.unibounty.com/task/20251216/abc123.jpg",
    "width": 1920,
    "height": 1080,
    "size": 256000  // 字节
  }
}
```

**前端实现提示**:
```javascript
// 图片压缩后再上传
import { compressImage } from '@/utils/image';

async function uploadImage(file) {
  // 1. 客户端压缩（大于1MB的压缩到800KB以下）
  const compressed = await compressImage(file, {
    maxWidth: 1920,
    quality: 0.8
  });
  
  // 2. 显示 Mock 进度条
  const formData = new FormData();
  formData.append('file', compressed);
  formData.append('type', 'TASK');
  
  // 3. 上传
  const res = await axios.post('/upload/image', formData, {
    onUploadProgress: (e) => {
      // 实际进度可能跳跃，用 Mock 进度更平滑
      const mockProgress = Math.min(
        (e.loaded / e.total) * 100,
        95  // 先到95%，等服务器响应再到100%
      );
      updateProgress(mockProgress);
    }
  });
  
  updateProgress(100);
  return res.data.data.url;
}
```

---

## 🌍 8. 定位与地图

### 8.1 地理编码
**接口**: `GET /map/geocode`

**说明**: 根据地址获取经纬度

**请求参数**:
```
?address=清华大学紫荆公寓11号楼
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "address": "清华大学紫荆公寓11号楼",
    "latitude": 39.9990,
    "longitude": 116.3266
  }
}
```

---

### 8.2 逆地理编码
**接口**: `GET /map/reverse-geocode`

**请求参数**:
```
?latitude=39.9990
&longitude=116.3266
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "address": "北京市海淀区清华大学紫荆公寓11号楼",
    "poi": "菜鸟驿站"
  }
}
```

---

## 🛡️ 9. 风控与限流

### Sentinel 限流说明
后端使用 Sentinel 对高频接口做了限流保护，前端需要正确处理限流响应。

**被限流时的响应**:
```json
{
  "code": 429,
  "message": "操作太频繁，请稍后再试",
  "data": {
    "retryAfter": 3  // 建议重试时间(秒)
  }
}
```

**前端处理建议**:
```javascript
if (res.code === 429) {
  const retryAfter = res.data?.retryAfter || 3;
  Toast.fail(`手速太快啦！${retryAfter}秒后再试`);
  
  // 显示倒计时
  startCountdown(retryAfter);
}
```

**被保护的接口** (QPS 限制):
- `/task/{id}/grab` - 单任务 20 QPS
- `/task/publish` - 单用户 1 次/分钟
- `/auth/sms/send` - 单手机号 1 次/分钟

---

## 🧪 10. 测试账号

开发/测试环境提供以下测试账号：

| 手机号 | 验证码 | 角色 | 备注 |
|-------|-------|-----|-----|
| 13800138001 | 123456 | 普通用户 | 信誉分 98.5 |
| 13800138002 | 123456 | 高频发单者 | 已发布 100+ 任务 |
| 13800138003 | 123456 | 高频接单者 | 已接 200+ 任务 |
| 13800138999 | 123456 | 信誉低用户 | 信誉分 45.0 (测试风控) |

---

## 📱 11. 性能优化建议

### 11.1 骨架屏 (Skeleton)
所有列表页、详情页加载时展示骨架屏，避免白屏：
```html
<van-skeleton :loading="loading" :row="5">
  <TaskCard :data="task" />
</van-skeleton>
```

### 11.2 虚拟滚动
任务列表使用虚拟滚动，只渲染可视区域：
```javascript
import { RecycleScroller } from 'vue-virtual-scroller';
```

### 11.3 图片懒加载
```html
<van-image lazy-load :src="task.images[0]" />
```

### 11.4 乐观 UI
点赞、收藏等操作先更新 UI，再调 API：
```javascript
// 乐观更新
isLiked.value = !isLiked.value;
likeCount.value += isLiked.value ? 1 : -1;

try {
  await api.like(taskId);
} catch (error) {
  // 失败则回滚
  isLiked.value = !isLiked.value;
  likeCount.value += isLiked.value ? 1 : -1;
  Toast.fail('操作失败');
}
```

### 11.5 请求防抖
所有按钮点击添加防抖：
```javascript
import { useDebounceFn } from '@vueuse/core';

const handleSubmit = useDebounceFn(() => {
  // 提交逻辑
}, 1500);
```

---

## 🎨 12. UI 组件库推荐配置

### Vant 4 (推荐)
```javascript
// main.js
import { Button, Toast, Dialog, ActionSheet } from 'vant';
import 'vant/lib/index.css';

// 配置主题色
import { ConfigProvider } from 'vant';
<ConfigProvider theme-vars={{
  primaryColor: '#FF5722',  // 活力橙
  dangerColor: '#FF4757',   // 警告红
  successColor: '#00E676'   // 荧光绿
}}>
  <App />
</ConfigProvider>
```

---

## 🔄 13. WebSocket 实时通知

### 连接地址
```
ws://localhost:8080/ws
```

### 消息格式
服务器推送的消息统一为 JSON 格式：

```json
{
  "type": "TASK_GRABBED",  // 消息类型
  "data": {
    "taskId": "T20251216001",
    "grabberName": "追风少年"
  },
  "timestamp": 1702713600000
}
```

### 消息类型
| Type | 说明 | 前端处理 |
|------|------|---------|
| TASK_GRABBED | 你的任务被接单 | Toast + 刷新列表 |
| ORDER_COMPLETED | 订单完成 | Toast + 刷新订单详情 |
| MESSAGE_RECEIVED | 新消息 | 铃铛显示红点 |
| BALANCE_CHANGED | 余额变动 | 更新钱包余额 |

### 前端连接示例
```javascript
const ws = new WebSocket('ws://localhost:8080/ws');

ws.onopen = () => {
  // 发送认证
  ws.send(JSON.stringify({
    type: 'AUTH',
    token: localStorage.getItem('token')
  }));
};

ws.onmessage = (event) => {
  const msg = JSON.parse(event.data);
  
  switch (msg.type) {
    case 'TASK_GRABBED':
      Toast.success('你的任务被接单啦！');
      refreshTaskList();
      break;
    // ... 其他类型
  }
};

ws.onerror = () => {
  Toast.fail('实时连接断开，刷新试试');
};
```

---

## 📞 技术支持

- **后端团队联系人**: Backend Team
- **API 问题反馈**: [GitHub Issues](https://github.com/unibounty/backend/issues)
- **紧急联系**: backend@unibounty.com

---

## 📝 更新日志

### v1.0.0 (2025-12-16)
- ✅ 初始版本发布
- ✅ 完成用户认证、任务、订单、钱包全模块 API
- ✅ 添加 Sentinel 限流说明
- ✅ 添加性能优化建议

---

**祝开发愉快！有任何问题随时联系后端团队 🚀**
