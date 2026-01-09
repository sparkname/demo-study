# Uni-Bounty 校园悬赏平台 - 前端

## 📖 项目简介

Uni-Bounty 是一款面向高校学生的校园悬赏任务平台 H5 应用，采用现代化的 Cyber-Sport 电竞风格设计，提供快递代取、外卖代拿、打印跑腿等校园互助服务。

## 🚀 技术栈

- **框架**: Vue 3.4 + Vite 5
- **UI 组件**: Vant 4
- **状态管理**: Pinia
- **路由**: Vue Router 4
- **HTTP 请求**: Axios
- **样式**: SCSS
- **工具库**: dayjs, @vueuse/core

## 🎨 设计特色

- **Mobile First**: 专为移动端优化的响应式设计
- **Cyber-Sport 风格**: 活力橙(#FF5722) + 荧光绿(#00E676) 配色
- **DIN Condensed 数字字体**: 赏金数字更具视觉冲击力
- **骨架屏加载**: 优雅的加载体验
- **振动反馈**: 抢单成功时触发手机振动

## 📁 项目结构

```
src/
├── api/                # API 接口层
│   ├── request.js     # Axios 实例配置
│   ├── user.js        # 用户相关 API
│   ├── task.js        # 任务相关 API
│   ├── order.js       # 订单相关 API
│   ├── wallet.js      # 钱包相关 API
│   ├── message.js     # 消息相关 API
│   └── upload.js      # 上传相关 API
├── assets/            # 静态资源
├── components/        # 公共组件
├── mock/              # Mock 数据服务
├── router/            # 路由配置
├── stores/            # Pinia 状态管理
├── styles/            # 全局样式
│   ├── variables.scss # 设计变量
│   └── global.scss    # 全局样式
├── utils/             # 工具函数
│   ├── constants.js   # 常量定义
│   └── helpers.js     # 辅助函数
├── views/             # 页面组件
│   ├── TaskHall/      # 任务大厅
│   ├── TaskDetail/    # 任务详情
│   ├── Publish/       # 发布任务
│   ├── Orders/        # 我的订单
│   ├── OrderDetail/   # 订单详情
│   ├── Login/         # 登录
│   ├── Profile/       # 个人中心
│   ├── Wallet/        # 我的钱包
│   ├── Messages/      # 消息通知
│   ├── Search/        # 搜索
│   └── NotFound/      # 404
├── App.vue            # 根组件
└── main.js            # 入口文件
```

## 🛠️ 开发指南

### 安装依赖

```bash
npm install
```

### 启动开发服务器

```bash
npm run dev
```

访问 http://localhost:3000

### 构建生产版本 

```bash
npm run build
```

### 预览生产版本

```bash
npm run preview
```

## ⚙️ 环境配置

### 开发环境 (.env.development)

```env
VITE_API_BASE_URL=http://localhost:8080/api
VITE_USE_MOCK=false
```

### 生产环境 (.env.production)

```env
VITE_API_BASE_URL=/api
VITE_USE_MOCK=false
```

## 📱 主要功能

### 1. 任务大厅
- 任务列表虚拟滚动
- 下拉刷新 + 上拉加载
- 分类筛选 (最新/赏金/距离)
- 任务卡片展示

### 2. 抢单功能 ⚡
- 防抖处理 (1.5s)
- 乐观 UI 更新
- 振动反馈
- Sentinel 限流处理 (429)
- 抢单成功动画

### 3. 发布任务
- 智能识别文字描述
- 分类选择
- 赏金滑块
- 图片上传

### 4. 订单管理
- 我接的单 / 我发布的
- 订单状态追踪
- 完成确认

### 5. 用户中心
- 登录/注册 (短信验证码)
- 个人资料
- 钱包余额
- 消息通知

## 🔒 安全特性

- Token 自动刷新
- 401 自动跳转登录
- 敏感操作防抖
- XSS 防护

## 🎯 测试账号

```
手机号: 13800138001
验证码: 123456
```

## 📄 License

MIT
