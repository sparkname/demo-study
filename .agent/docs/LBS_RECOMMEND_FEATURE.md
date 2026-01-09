# LBS & 推荐功能实现总结

## 🌍 地理位置服务 (LBS)

### 后端实现

#### 1. 数据库修改
- 在 `task` 表添加了 `latitude`, `longitude`, `geo_hash` 字段
- 创建了 `geo_hash` 索引用于快速位置检索

#### 2. 新增文件
- **`GeoHashUtil.java`** - GeoHash 编码工具类
  - `encode()` - 经纬度编码为 GeoHash
  - `calculateDistance()` - Haversine 公式计算两点距离
  - `formatDistance()` - 距离格式化显示

- **`GeoService.java`** - 地理位置服务
  - `addTaskLocation()` - 添加任务位置到 Redis GEO
  - `getNearbyTasks()` - 使用 Redis GEORADIUS 查询附近任务
  - `getNearbyTasksByGeoHash()` - MySQL GeoHash 前缀查询（降级方案）

- **`GeoController.java`** - LBS API 控制器
  - `GET /geo/nearby` - 获取附近任务
  - `GET /geo/distance` - 计算两点距离
  - `GET /geo/geohash` - 生成 GeoHash
  - `POST /geo/sync` - 同步任务位置到 Redis

#### 3. 修改文件
- **`Task.java`** - 添加 latitude, longitude, geoHash, distance 字段
- **`TaskService.java`** - createTask 方法支持保存位置信息并注册到 Redis GEO

### 前端实现

#### 新增文件
- **`api/geo.js`** - LBS API 封装
  - `getNearbyTasks()` - 获取附近任务
  - `getCurrentLocation()` - 获取用户当前位置
  - `formatDistance()` - 距离格式化

#### 修改文件
- **`TaskHall/index.vue`** - 添加"附近"Tab，支持基于位置的任务查询

---

## 📊 任务推荐系统

### 后端实现

#### 1. 数据库修改
- 创建 `user_task_behavior` 表记录用户行为

#### 2. 新增文件
- **`UserTaskBehavior.java`** - 用户行为实体类
- **`UserTaskBehaviorMapper.java`** - 行为数据访问层
  - `getUserCategoryPreferences()` - 获取用户分类偏好
  - `getSimilarUsers()` - 获取相似用户（协同过滤）
  
- **`RecommendService.java`** - 推荐服务
  - 基于内容的推荐（用户历史分类偏好）
  - 协同过滤推荐（相似用户行为）
  - 热门任务兜底策略
  - Redis 缓存推荐结果（30分钟过期）

- **`RecommendController.java`** - 推荐 API 控制器
  - `GET /recommend/tasks` - 获取个性化推荐
  - `GET /recommend/hot` - 获取热门任务
  - `POST /recommend/behavior` - 记录用户行为
  - `GET /recommend/preferences` - 获取用户偏好分析

#### 3. 修改文件
- **`TaskController.java`** - getTaskDetail 方法自动记录浏览行为

### 前端实现

#### 新增文件
- **`api/recommend.js`** - 推荐 API 封装

#### 修改文件
- **`TaskHall/index.vue`** - 添加"推荐"Tab（默认选中）
- **`stores/task.js`** - 添加 setTasks 方法

---

## 🔧 网关配置

在 `gateway-service/application.yml` 添加：
- `/api/geo/**` - 路由到 bounty-task
- `/api/recommend/**` - 路由到 bounty-task

---

## 📝 API 使用示例

### 获取附近任务
```
GET /api/geo/nearby?latitude=39.997&longitude=116.327&radius=2000&limit=20
```

### 获取个性化推荐
```
GET /api/recommend/tasks?limit=10
Header: X-User-Id: {userId}
```

### 记录用户行为
```
POST /api/recommend/behavior
Header: X-User-Id: {userId}
Body: { "taskId": 123, "behaviorType": "VIEW", "category": "EXPRESS" }
```

---

## 🚀 运行迁移

如果数据库已存在，运行迁移脚本：
```sql
source mysql-docker/migration_lbs.sql
```

或者重新初始化：
```sql
source mysql-docker/init.sql
```
