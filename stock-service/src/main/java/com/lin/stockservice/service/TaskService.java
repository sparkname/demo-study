package com.lin.stockservice.service;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lin.stockservice.dto.TaskCreateDTO;
import com.lin.stockservice.dto.TaskVO;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.mapper.TaskMapper;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 任务服务 - 核心业务逻辑
 */
@Service
public class TaskService {

    @Autowired
    private TaskMapper taskMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private RedissonClient redissonClient;

    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    // Redis 任务状态 Key 前缀
    private static final String TASK_STATUS_KEY = "task:status:";
    private static final String TASK_HUNTER_KEY = "task:hunter:";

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

        taskMapper.insert(task);

        // 预热到 Redis：任务状态设为待抢(0)
        redisTemplate.opsForValue().set(
                TASK_STATUS_KEY + task.getId(),
                "0",
                24, TimeUnit.HOURS
        );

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

        // ============ 第一层：Redis Lua 原子抢单 ============
        String luaScript =
                "local statusKey = KEYS[1] " +
                "local hunterKey = KEYS[2] " +
                "local hunterId = ARGV[1] " +
                "local currentStatus = redis.call('GET', statusKey) " +
                // 检查状态是否为 0（待抢）
                "if currentStatus == '0' then " +
                "    redis.call('SET', statusKey, '1') " +     // 设为进行中
                "    redis.call('SET', hunterKey, hunterId) " + // 记录抢单者
                "    return 1 " +                              // 成功
                "else " +
                "    return 0 " +                              // 失败
                "end";

        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(luaScript);
        redisScript.setResultType(Long.class);

        List<String> keys = Arrays.asList(
                TASK_STATUS_KEY + taskId,
                TASK_HUNTER_KEY + taskId
        );

        Long grabResult = redisTemplate.execute(redisScript, keys, hunterId.toString());

        if (grabResult != null && grabResult == 1) {
            // ============ 第二层：发送 MQ 异步持久化 ============
            String message = taskId + ":" + hunterId + ":" + System.currentTimeMillis();
            rocketMQTemplate.convertAndSend("TASK_GRABBED", message);
            
            System.out.println("🎉 用户 " + hunterId + " 抢单成功！任务ID: " + taskId);
            result.put("success", true);
            result.put("message", "🎉 抢单成功！请尽快完成任务");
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
        vo.setPublisherId(task.getPublisherId());
        vo.setHunterId(task.getHunterId());
        vo.setTitle(task.getTitle());
        vo.setDescription(task.getDescription());
        vo.setCategory(task.getCategory());
        vo.setBounty(task.getBounty());
        vo.setStatus(task.getStatus());
        vo.setStatusText(TaskVO.getStatusText(task.getStatus()));
        vo.setDeadline(task.getDeadline());
        vo.setLocation(task.getLocation());
        vo.setImageUrl(task.getImageUrl());
        vo.setContactInfo(task.getContactInfo());
        vo.setRemark(task.getRemark());
        vo.setGrabTime(task.getGrabTime());
        vo.setCompleteTime(task.getCompleteTime());
        vo.setCreateTime(task.getCreateTime());
        return vo;
    }
}
