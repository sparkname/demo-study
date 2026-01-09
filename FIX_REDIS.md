# 修复 Redis 任务状态缓存问题

如果遇到 "手慢了，任务已被其他人抢走或状态不可抢" 的错误，请按以下步骤修复：

## 方法 1: 重启 stock-service（推荐）

重启 `stock-service` 微服务后，MinIO bucket 会自动设置为公开访问，解决图片 403 问题。

## 方法 2: 调用同步 API（修复 Redis 缓存）

在浏览器控制台中执行以下命令：

```javascript
// 同步所有待抢任务的 Redis 状态
fetch('http://localhost:8080/task/admin/sync-redis', {
  method: 'POST',
  headers: {
    'Authorization': localStorage.getItem('token') ? 'Bearer ' + localStorage.getItem('token') : ''
  }
})
.then(res => res.json())
.then(data => console.log('同步结果:', data))
.catch(err => console.error('同步失败:', err))
```

或者重置特定任务（将 `{taskId}` 替换为实际的任务ID）：

```javascript
// 重置单个任务的 Redis 状态
fetch('http://localhost:8080/task/admin/reset-status/{taskId}', {
  method: 'POST',
  headers: {
    'Authorization': localStorage.getItem('token') ? 'Bearer ' + localStorage.getItem('token') : ''
  }
})
.then(res => res.json())
.then(data => console.log('重置结果:', data))
.catch(err => console.error('重置失败:', err))
```

## 方法 3: 使用 curl 命令

```bash
# 同步所有任务状态
curl -X POST http://localhost:8080/task/admin/sync-redis

# 重置单个任务（将 1 替换为实际任务ID）
curl -X POST http://localhost:8080/task/admin/reset-status/1
```

## 问题原因

1. **Redis 缓存问题**: 当任务创建或状态变更时，Redis 中的状态可能与数据库不同步
2. **MinIO 403 错误**: Bucket 没有设置为公开访问策略
3. **头像显示问题**: 数据库中存储了外部 URL（via.placeholder.com），该服务可能不可用

## 修复内容

1. `MinioService.java` - 添加了 `@PostConstruct` 初始化方法，自动设置 bucket 公开访问
2. `TaskService.java` - 添加了 `syncAllTaskStatusToRedis()` 和 `resetTaskRedisStatus()` 方法
3. `TaskController.java` - 添加了 `/admin/sync-redis` 和 `/admin/reset-status/{taskId}` API
4. `init.sql` - 将测试用户头像从外部 URL 改为 NULL（前端会使用默认头像）
