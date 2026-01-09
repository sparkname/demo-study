package com.lin.stockservice.service;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.stockservice.dto.TaskCreateDTO;
import com.lin.stockservice.dto.TaskVO;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.feign.UserFeignClient;
import com.lin.stockservice.mapper.TaskMapper;
import com.lin.stockservice.util.GeoHashUtil;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 任务服务 - 核心业务逻辑
 */
@Service
public class TaskService extends ServiceImpl<TaskMapper, Task> {

    @Autowired
    private TaskMapper taskMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private RedissonClient redissonClient;

    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    @Resource
    private UserFeignClient userFeignClient;

    @Autowired(required = false)
    private GeoService geoService;

    // Redis 任务状态 Key 前缀
    private static final String TASK_STATUS_KEY = "task:status:";
    private static final String TASK_HUNTER_KEY = "task:hunter:";
    private static final String TASK_VIEW_COUNT_KEY = "task:view:";

    /**
     * 创建任务
     */
    public Task createTask(Long publisherId, TaskCreateDTO dto) {
        Task task = new Task();
        task.setPublisherId(publisherId);
        task.setTitle(dto.getTitle());
        task.setDescription(dto.getDescription());
        task.setCategory(dto.getCategory() != null ? dto.getCategory() : "OTHER");
        task.setBounty(dto.getBounty());
        task.setStatus(Task.STATUS_WAITING);
        task.setDeadline(dto.getDeadline());
        task.setLocation(dto.getLocation());
        task.setContactInfo(dto.getContactInfo());
        task.setRemark(dto.getRemark());

        // 保存图片URL（多图用逗号分隔）
        if (dto.getImages() != null && !dto.getImages().isEmpty()) {
            task.setImageUrl(String.join(",", dto.getImages()));
        }

        // ============ LBS: 处理地理位置信息 ============
        Double latitude = null;
        Double longitude = null;

        // 从 startPoint 或 endPoint 获取坐标
        if (dto.getStartPoint() != null) {
            Object lat = dto.getStartPoint().get("latitude");
            Object lon = dto.getStartPoint().get("longitude");
            if (lat != null && lon != null) {
                latitude = ((Number) lat).doubleValue();
                longitude = ((Number) lon).doubleValue();
            }
        }
        // 如果 startPoint 没有坐标，尝试从 endPoint 获取
        if ((latitude == null || longitude == null) && dto.getEndPoint() != null) {
            Object lat = dto.getEndPoint().get("latitude");
            Object lon = dto.getEndPoint().get("longitude");
            if (lat != null && lon != null) {
                latitude = ((Number) lat).doubleValue();
                longitude = ((Number) lon).doubleValue();
            }
        }

        // 保存坐标和 GeoHash
        if (latitude != null && longitude != null && latitude != 0 && longitude != 0) {
            task.setLatitude(BigDecimal.valueOf(latitude));
            task.setLongitude(BigDecimal.valueOf(longitude));
            task.setGeoHash(GeoHashUtil.encode(latitude, longitude));
            System.out.println("📍 任务位置: lat=" + latitude + ", lon=" + longitude + ", geoHash=" + task.getGeoHash());
        }

        taskMapper.insert(task);

        // 预热到 Redis：任务状态设为待抢(0)
        redisTemplate.opsForValue().set(
                TASK_STATUS_KEY + task.getId(),
                "0",
                24, TimeUnit.HOURS);

        // 添加到 Redis GEO（用于附近任务查询）
        if (latitude != null && longitude != null && geoService != null) {
            try {
                geoService.addTaskLocation(task.getId(), latitude, longitude);
                System.out.println("🌍 任务已添加到 Redis GEO: ID=" + task.getId());
            } catch (Exception e) {
                System.err.println("⚠️ Redis GEO 添加失败（不影响任务创建）: " + e.getMessage());
            }
        }

        System.out.println("✅ 任务创建成功，ID: " + task.getId() + "，已预热到 Redis");
        return task;
    }

    /**
     * 🔥🔥🔥 高并发抢单核心逻辑 🔥🔥🔥
     * 使用 Redis Lua 脚本保证原子性
     */
    @SentinelResource(value = "grabTask", blockHandler = "grabTaskBlockHandler")
    public Map<String, Object> grabTask(Long taskId, Long hunterId) {
        Map<String, Object> result = new HashMap<>();

        // ============ 第0层：检查任务是否存在及发布者 ============
        Task dbTask = taskMapper.selectById(taskId);
        if (dbTask == null) {
            result.put("success", false);
            result.put("message", "任务不存在");
            return result;
        }

        // ⚠️ 关键检查：不能抢自己发布的任务
        if (hunterId.equals(dbTask.getPublisherId())) {
            result.put("success", false);
            result.put("message", "😅 不能抢自己发布的任务哦");
            return result;
        }

        // ============ 预检查：确保任务状态已预热到 Redis ============
        String statusKey = TASK_STATUS_KEY + taskId;
        String currentRedisStatus = redisTemplate.opsForValue().get(statusKey);

        // 如果 Redis 中没有该任务的状态，从数据库加载并预热
        if (currentRedisStatus == null) {
            // 只有待抢状态的任务才预热为 "0"，其他状态预热为实际状态
            String statusToCache = String.valueOf(dbTask.getStatus());
            redisTemplate.opsForValue().set(statusKey, statusToCache, 24, TimeUnit.HOURS);
            System.out.println("📦 任务 " + taskId + " 状态已从数据库预热到 Redis: " + statusToCache);
            currentRedisStatus = statusToCache;
        }

        // 快速失败：如果 Redis 中状态不是待抢(0)，直接返回
        if (!"0".equals(currentRedisStatus)) {
            result.put("success", false);
            result.put("message", "😢 手慢了，任务已被其他人抢走或状态不可抢");
            return result;
        }

        // ============ 第一层：Redis Lua 原子抢单 ============
        String luaScript = "local statusKey = KEYS[1] " +
                "local hunterKey = KEYS[2] " +
                "local hunterId = ARGV[1] " +
                "local currentStatus = redis.call('GET', statusKey) " +
                // 检查状态是否为 0（待抢）
                "if currentStatus == '0' then " +
                "    redis.call('SET', statusKey, '1') " + // 设为进行中
                "    redis.call('SET', hunterKey, hunterId) " + // 记录抢单者
                "    return 1 " + // 成功
                "else " +
                "    return 0 " + // 失败
                "end";

        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(luaScript);
        redisScript.setResultType(Long.class);

        List<String> keys = Arrays.asList(
                TASK_STATUS_KEY + taskId,
                TASK_HUNTER_KEY + taskId);

        Long grabResult = redisTemplate.execute(redisScript, keys, hunterId.toString());

        if (grabResult != null && grabResult == 1) {
            // ============ 第二层：发送 MQ 异步持久化 ============
            try {
                String message = taskId + ":" + hunterId + ":" + System.currentTimeMillis();
                rocketMQTemplate.convertAndSend("TASK_GRABBED", message);

                System.out.println("🎉 用户 " + hunterId + " 抢单成功！任务ID: " + taskId + " (异步MQ)");
                result.put("success", true);
                result.put("message", "🎉 抢单成功！请尽快完成任务");
            } catch (Exception e) {
                // ============ 降级方案：MQ 失败时直接同步更新数据库 ============
                System.out.println("⚠️ MQ 发送失败，启用降级方案（同步写库），错误: " + e.getMessage());
                try {
                    // 直接更新数据库
                    dbTask.setHunterId(hunterId);
                    dbTask.setStatus(Task.STATUS_IN_PROGRESS);
                    dbTask.setGrabTime(java.time.LocalDateTime.now());
                    taskMapper.updateById(dbTask);

                    System.out.println("🎉 用户 " + hunterId + " 抢单成功！任务ID: " + taskId + " (同步写库)");
                    result.put("success", true);
                    result.put("message", "🎉 抢单成功！请尽快完成任务");
                } catch (Exception dbEx) {
                    // 数据库写入也失败，回滚 Redis 状态
                    System.out.println("❌ 降级写库也失败，回滚 Redis 状态，错误: " + dbEx.getMessage());
                    redisTemplate.opsForValue().set(TASK_STATUS_KEY + taskId, "0");
                    redisTemplate.delete(TASK_HUNTER_KEY + taskId);
                    result.put("success", false);
                    result.put("message", "😢 系统繁忙，请稍后再试");
                }
            }
        } else {
            System.out.println("❌ 用户 " + hunterId + " 抢单失败，任务 " + taskId + " 已被抢走");
            result.put("success", false);
            result.put("message", "😢 手慢了，任务已被其他人抢走");
        }

        return result;
    }

    /**
     * Sentinel 限流降级处理方法
     */
    public Map<String, Object> grabTaskBlockHandler(Long taskId, Long hunterId, BlockException ex) {
        System.out.println("⚠️ 触发限流！用户: " + hunterId + "，任务: " + taskId);
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "🔥 哎呀，太火爆了！请稍后再试");
        return result;
    }

    /**
     * 提交任务（猎人完成后提交验收）
     */
    public boolean submitTask(Long taskId, Long hunterId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            return false;
        }
        if (!hunterId.equals(task.getHunterId())) {
            return false;
        }
        if (task.getStatus() != Task.STATUS_IN_PROGRESS) {
            return false;
        }

        task.setStatus(Task.STATUS_PENDING);
        taskMapper.updateById(task);

        // 更新 Redis 状态
        redisTemplate.opsForValue().set(TASK_STATUS_KEY + taskId, "2");

        return true;
    }

    /**
     * 确认验收（发布者验收通过）
     * 注意：这里的资金结算会在 Controller 层通过分布式事务处理
     */
    public boolean confirmTask(Long taskId, Long publisherId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            return false;
        }
        if (!publisherId.equals(task.getPublisherId())) {
            return false;
        }
        if (task.getStatus() != Task.STATUS_PENDING) {
            return false;
        }

        task.setStatus(Task.STATUS_COMPLETED);
        task.setCompleteTime(LocalDateTime.now());
        taskMapper.updateById(task);

        // 清理 Redis
        redisTemplate.delete(TASK_STATUS_KEY + taskId);
        redisTemplate.delete(TASK_HUNTER_KEY + taskId);

        return true;
    }

    /**
     * 取消任务
     */
    public boolean cancelTask(Long taskId, Long publisherId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            return false;
        }
        if (!publisherId.equals(task.getPublisherId())) {
            return false;
        }
        // 只有待抢状态可以取消
        if (task.getStatus() != Task.STATUS_WAITING) {
            return false;
        }

        task.setStatus(Task.STATUS_CANCELLED);
        taskMapper.updateById(task);

        // 清理 Redis
        redisTemplate.delete(TASK_STATUS_KEY + taskId);

        return true;
    }

    /**
     * 删除任务记录
     */
    public boolean deleteTask(Long taskId) {
        try {
            // 清理 Redis 中的任务状态
            redisTemplate.delete(TASK_STATUS_KEY + taskId);
            redisTemplate.delete(TASK_HUNTER_KEY + taskId);
            redisTemplate.delete(TASK_VIEW_COUNT_KEY + taskId);

            // 从数据库删除任务
            int result = taskMapper.deleteById(taskId);
            return result > 0;
        } catch (Exception e) {
            System.err.println("删除任务失败: " + e.getMessage());
            return false;
        }
    }

    /**
     * 获取任务详情
     */
    public Task getTaskById(Long taskId) {
        return taskMapper.selectById(taskId);
    }

    /**
     * 获取待抢任务列表
     */
    public Page<Task> getWaitingTasks(int page, int size, String category) {
        Page<Task> pageParam = new Page<>(page, size);
        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.eq("status", Task.STATUS_WAITING);
        if (category != null && !category.isEmpty()) {
            wrapper.eq("category", category);
        }
        wrapper.orderByDesc("create_time");
        return taskMapper.selectPage(pageParam, wrapper);
    }

    /**
     * 获取用户发布的任务
     */
    public List<Task> getMyPublishedTasks(Long userId) {
        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.eq("publisher_id", userId);
        wrapper.orderByDesc("create_time");
        return taskMapper.selectList(wrapper);
    }

    /**
     * 获取用户接的任务
     */
    public List<Task> getMyGrabbedTasks(Long userId) {
        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.eq("hunter_id", userId);
        wrapper.orderByDesc("grab_time");
        return taskMapper.selectList(wrapper);
    }

    /**
     * 更新任务图片URL
     */
    public void updateTaskImage(Long taskId, String imageUrl) {
        Task task = taskMapper.selectById(taskId);
        if (task != null) {
            task.setImageUrl(imageUrl);
            taskMapper.updateById(task);
        }
    }

    /**
     * 转换为 VO
     */
    public TaskVO toTaskVO(Task task) {
        TaskVO vo = new TaskVO();
        vo.setId(task.getId());
        vo.setOrderId(task.getId()); // 订单ID等于任务ID
        vo.setPublisherId(task.getPublisherId());
        vo.setHunterId(task.getHunterId());
        vo.setTitle(task.getTitle());
        vo.setDescription(task.getDescription());
        vo.setCategory(task.getCategory());
        vo.setBounty(task.getBounty());
        vo.setStatus(task.getStatus());
        vo.setStatusText(TaskVO.getStatusText(task.getStatus()));
        vo.setStatusCode(TaskVO.getStatusCode(task.getStatus())); // 添加状态码字符串
        vo.setDeadline(task.getDeadline());
        vo.setLocation(task.getLocation());
        vo.setImageUrl(task.getImageUrl());
        vo.setContactInfo(task.getContactInfo());
        vo.setRemark(task.getRemark());
        vo.setGrabTime(task.getGrabTime());
        vo.setCompleteTime(task.getCompleteTime());
        vo.setCreateTime(task.getCreateTime());
        vo.setUpdateTime(task.getUpdateTime() != null ? task.getUpdateTime() : task.getCreateTime());
        return vo;
    }

    /**
     * 转换为 VO（包含发布者详细信息）
     */
    public TaskVO toTaskVOWithPublisher(Task task) {
        TaskVO vo = toTaskVO(task);

        // 获取发布者详细信息
        if (task.getPublisherId() != null) {
            try {
                Map<String, Object> publisherInfo = userFeignClient.getUserDetail(task.getPublisherId());
                if (publisherInfo != null && Boolean.TRUE.equals(publisherInfo.get("success"))) {
                    String nickname = (String) publisherInfo.get("nickname");
                    String avatar = (String) publisherInfo.get("avatar");
                    Integer reputationScore = (Integer) publisherInfo.get("reputationScore");

                    // 设置扁平化字段（向后兼容）
                    vo.setPublisherName(nickname);
                    vo.setPublisherAvatar(avatar);
                    vo.setPublisherReputationScore(reputationScore);

                    // 计算发布者的发布任务数和完成率
                    Long publisherId = task.getPublisherId();
                    QueryWrapper<Task> countWrapper = new QueryWrapper<>();
                    countWrapper.eq("publisher_id", publisherId);
                    long publishCount = taskMapper.selectCount(countWrapper);
                    vo.setPublisherPublishCount((int) publishCount);

                    QueryWrapper<Task> completeWrapper = new QueryWrapper<>();
                    completeWrapper.eq("publisher_id", publisherId);
                    completeWrapper.eq("status", Task.STATUS_COMPLETED);
                    long completeCount = taskMapper.selectCount(completeWrapper);
                    vo.setPublisherCompleteCount((int) completeCount);

                    // 计算完成率
                    double completeRate = 0.0;
                    if (publishCount > 0) {
                        completeRate = (double) completeCount / publishCount * 100;
                        completeRate = Math.round(completeRate * 10) / 10.0; // 保留一位小数
                    }
                    vo.setPublisherCompleteRate(completeRate);

                    // 设置嵌套的 publisher 对象（前端期望的格式）
                    TaskVO.PublisherInfo publisherObj = new TaskVO.PublisherInfo();
                    publisherObj.setId(publisherId);
                    publisherObj.setNickname(nickname);
                    publisherObj.setAvatar(avatar);
                    publisherObj.setCreditScore(reputationScore);
                    publisherObj.setPublishCount((int) publishCount);
                    publisherObj.setCompleteCount((int) completeCount);
                    publisherObj.setCompleteRate(completeRate);
                    vo.setPublisher(publisherObj);
                }
            } catch (Exception e) {
                System.err.println("获取发布者信息失败: " + e.getMessage());
            }
        }

        // 获取接单者详细信息
        if (task.getHunterId() != null) {
            try {
                Map<String, Object> hunterInfo = userFeignClient.getUserDetail(task.getHunterId());
                if (hunterInfo != null && Boolean.TRUE.equals(hunterInfo.get("success"))) {
                    String nickname = (String) hunterInfo.get("nickname");
                    String avatar = (String) hunterInfo.get("avatar");
                    Integer reputationScore = (Integer) hunterInfo.get("reputationScore");

                    vo.setHunterName(nickname);
                    vo.setHunterAvatar(avatar);

                    // 设置嵌套的 hunter 对象
                    TaskVO.HunterInfo hunterObj = new TaskVO.HunterInfo();
                    hunterObj.setId(task.getHunterId());
                    hunterObj.setNickname(nickname);
                    hunterObj.setAvatar(avatar);
                    hunterObj.setCreditScore(reputationScore);
                    vo.setHunter(hunterObj);
                }
            } catch (Exception e) {
                System.err.println("获取接单者信息失败: " + e.getMessage());
            }
        }

        // 获取浏览量
        String viewCountStr = redisTemplate.opsForValue().get(TASK_VIEW_COUNT_KEY + task.getId());
        vo.setViewCount(viewCountStr != null ? Integer.parseInt(viewCountStr) : 0);

        return vo;
    }

    /**
     * 增加浏览量
     */
    public void incrementViewCount(Long taskId) {
        redisTemplate.opsForValue().increment(TASK_VIEW_COUNT_KEY + taskId);
    }

    /**
     * 获取任务列表（支持排序和多维度筛选）
     * 
     * @param page      页码
     * @param size      每页数量
     * @param category  分类
     * @param sortBy    排序方式
     * @param campus    校区
     * @param minBounty 最低赏金
     * @param maxBounty 最高赏金
     * @param deadline  截止时间筛选（today/3days/7days）
     */
    public Page<Task> getTaskListWithFilter(int page, int size, String category, String sortBy,
            String campus, Double minBounty, Double maxBounty,
            String deadline) {
        Page<Task> pageParam = new Page<>(page, size);
        QueryWrapper<Task> wrapper = new QueryWrapper<>();

        // 只查询待抢状态的任务
        wrapper.eq("status", Task.STATUS_WAITING);

        // 分类筛选
        if (category != null && !category.isEmpty()) {
            wrapper.eq("category", category);
        }

        // 校区筛选（根据 location 字段模糊匹配）
        if (campus != null && !campus.isEmpty()) {
            wrapper.like("location", campus);
        }

        // 赏金范围筛选
        if (minBounty != null && minBounty > 0) {
            wrapper.ge("bounty", minBounty);
        }
        if (maxBounty != null && maxBounty > 0) {
            wrapper.le("bounty", maxBounty);
        }

        // 截止时间筛选
        if (deadline != null && !deadline.isEmpty()) {
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime deadlineEnd = null;

            switch (deadline) {
                case "today":
                    // 今天截止
                    deadlineEnd = now.toLocalDate().atTime(23, 59, 59);
                    break;
                case "3days":
                    // 3天内截止
                    deadlineEnd = now.plusDays(3);
                    break;
                case "7days":
                    // 7天内截止
                    deadlineEnd = now.plusDays(7);
                    break;
            }

            if (deadlineEnd != null) {
                wrapper.le("deadline", deadlineEnd);
                wrapper.ge("deadline", now); // 排除已过期的
            }
        }

        // 排序
        if ("bounty".equals(sortBy)) {
            // 按赏金排序（从高到低）
            wrapper.orderByDesc("bounty");
        } else if ("bounty_asc".equals(sortBy)) {
            // 按赏金排序（从低到高）
            wrapper.orderByAsc("bounty");
        } else if ("deadline".equals(sortBy)) {
            // 按截止时间排序（最紧急的优先）
            wrapper.orderByAsc("deadline");
        } else if ("distance".equals(sortBy)) {
            // 按距离排序（暂时按创建时间，实际需要地理位置计算）
            wrapper.orderByDesc("create_time");
        } else {
            // 默认按创建时间排序（最新发布）
            wrapper.orderByDesc("create_time");
        }

        System.out.println("📊 任务筛选: category=" + category + ", sortBy=" + sortBy +
                ", campus=" + campus + ", bounty=[" + minBounty + "," + maxBounty +
                "], deadline=" + deadline);
        return taskMapper.selectPage(pageParam, wrapper);
    }

    /**
     * 获取任务列表（简化版，兼容旧接口）
     */
    public Page<Task> getTaskListWithFilter(int page, int size, String category, String sortBy, String campus) {
        return getTaskListWithFilter(page, size, category, sortBy, campus, null, null, null);
    }

    /**
     * 获取任务评价列表
     */
    public List<Map<String, Object>> getTaskReviews(Long taskId) {
        String sql = "SELECT r.*, u.nickname as reviewer_name, u.avatar as reviewer_avatar " +
                "FROM task_review r " +
                "LEFT JOIN bounty_db.user u ON r.reviewer_id = u.id " +
                "WHERE r.task_id = ? ORDER BY r.create_time DESC";

        // 使用原生 SQL 查询（简化实现）
        List<Map<String, Object>> results = new ArrayList<>();
        try {
            // 通过 MyBatis-Plus 的方式查询
            String reviewSql = "SELECT * FROM task_review WHERE task_id = " + taskId + " ORDER BY create_time DESC";
            List<Map<String, Object>> reviews = taskMapper.selectMaps(
                    new QueryWrapper<Task>().apply("1=1").last("LIMIT 0"));

            // 实际使用 JDBC 或其他方式
            // 这里简化返回空列表，实际需要实现 TaskReviewMapper
        } catch (Exception e) {
            System.err.println("获取评价列表失败: " + e.getMessage());
        }
        return results;
    }

    /**
     * 添加评价
     */
    public boolean addReview(Long taskId, Long reviewerId, Long targetId, Integer score, String content) {
        try {
            String sql = "INSERT INTO task_review (task_id, reviewer_id, target_id, score, content) " +
                    "VALUES (?, ?, ?, ?, ?)";
            // 简化实现：检查是否已评价
            String checkSql = "SELECT COUNT(*) FROM task_review WHERE task_id = ? AND reviewer_id = ?";

            // 这里需要使用 JdbcTemplate 或创建 TaskReviewMapper
            // 简化返回 true，实际需要实现
            return true;
        } catch (Exception e) {
            System.err.println("添加评价失败: " + e.getMessage());
            return false;
        }
    }

    /**
     * 记录分享
     */
    public void recordShare(Long taskId, Long userId, String shareType) {
        try {
            String sql = "INSERT INTO task_share_log (task_id, user_id, share_type) VALUES (?, ?, ?)";
            // 简化实现
            System.out.println("记录分享: taskId=" + taskId + ", userId=" + userId + ", type=" + shareType);
        } catch (Exception e) {
            System.err.println("记录分享失败: " + e.getMessage());
        }
    }

    /**
     * 统计用户发布的任务数
     */
    public long countByPublisherId(Long userId) {
        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.eq("publisher_id", userId);
        return taskMapper.selectCount(wrapper);
    }

    /**
     * 统计用户接单数
     */
    public long countByHunterId(Long userId) {
        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.eq("hunter_id", userId);
        return taskMapper.selectCount(wrapper);
    }

    /**
     * 统计用户完成的接单数
     */
    public long countCompletedByHunterId(Long userId) {
        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.eq("hunter_id", userId);
        wrapper.eq("status", Task.STATUS_COMPLETED);
        return taskMapper.selectCount(wrapper);
    }

    /**
     * 同步所有任务状态到 Redis（用于修复缓存不一致问题）
     * 将数据库中状态为 0（待抢）的任务同步到 Redis
     */
    public Map<String, Object> syncAllTaskStatusToRedis() {
        Map<String, Object> result = new HashMap<>();
        int syncedCount = 0;
        int errorCount = 0;

        try {
            // 查询所有状态为待抢(0)的任务
            QueryWrapper<Task> wrapper = new QueryWrapper<>();
            wrapper.eq("status", Task.STATUS_WAITING);
            List<Task> waitingTasks = taskMapper.selectList(wrapper);

            for (Task task : waitingTasks) {
                try {
                    // 重置 Redis 中的任务状态为 0
                    redisTemplate.opsForValue().set(
                            TASK_STATUS_KEY + task.getId(),
                            "0",
                            24, TimeUnit.HOURS);
                    // 清除可能存在的 hunter 信息
                    redisTemplate.delete(TASK_HUNTER_KEY + task.getId());
                    syncedCount++;
                } catch (Exception e) {
                    errorCount++;
                }
            }

            result.put("success", true);
            result.put("message", "任务状态同步完成");
            result.put("totalWaitingTasks", waitingTasks.size());
            result.put("syncedCount", syncedCount);
            result.put("errorCount", errorCount);

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "同步失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 重置单个任务的 Redis 状态（管理员/调试用）
     */
    public Map<String, Object> resetTaskRedisStatus(Long taskId) {
        Map<String, Object> result = new HashMap<>();

        try {
            Task task = taskMapper.selectById(taskId);
            if (task == null) {
                result.put("success", false);
                result.put("message", "任务不存在");
                return result;
            }

            // 将 Redis 状态设为与数据库一致
            redisTemplate.opsForValue().set(
                    TASK_STATUS_KEY + taskId,
                    String.valueOf(task.getStatus()),
                    24, TimeUnit.HOURS);

            // 如果是待抢状态，清除 hunter 信息
            if (task.getStatus() == Task.STATUS_WAITING) {
                redisTemplate.delete(TASK_HUNTER_KEY + taskId);
            }

            result.put("success", true);
            result.put("message", "任务 " + taskId + " 的 Redis 状态已重置为 " + task.getStatus());
            result.put("dbStatus", task.getStatus());
            result.put("redisStatus", redisTemplate.opsForValue().get(TASK_STATUS_KEY + taskId));

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "重置失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 解冻发布者资金（任务过期或取消时调用）
     */
    public void unfreezePublisherFunds(Long publisherId, java.math.BigDecimal amount, Long taskId) {
        if (amount == null || amount.compareTo(java.math.BigDecimal.ZERO) <= 0) {
            return;
        }

        try {
            // 调用 user-service 解冻资金
            Map<String, Object> result = userFeignClient.updateBalance(publisherId, amount, "UNFREEZE");

            if (result != null && "ok".equals(result.get("msg"))) {
                System.out.println("💰 [任务" + taskId + "] 成功解冻发布者 " + publisherId + " 的资金: ¥" + amount);
            } else {
                String errorMsg = result != null ? (String) result.get("msg") : "未知错误";
                System.err.println("⚠️ [任务" + taskId + "] 解冻资金失败: " + errorMsg);
            }
        } catch (Exception e) {
            System.err.println("❌ [任务" + taskId + "] 解冻资金异常: " + e.getMessage());
        }
    }
}
