package com.lin.stockservice.config;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.mapper.TaskMapper;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 任务状态缓存预热
 * 服务启动时将待抢任务状态预热到 Redis
 * 
 * 解决问题：数据库中已存在的待抢任务没有缓存到 Redis，导致抢单失败
 */
@Component
public class TaskCacheWarmup {

    @Autowired
    private TaskMapper taskMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    // Redis 任务状态 Key 前缀
    private static final String TASK_STATUS_KEY = "task:status:";

    /**
     * 服务启动时预热所有待抢任务状态到 Redis
     */
    @PostConstruct
    public void warmupTaskStatus() {
        try {
            System.out.println("🔥 开始预热任务状态到 Redis...");
            
            // 查询所有待抢状态的任务
            QueryWrapper<Task> wrapper = new QueryWrapper<>();
            wrapper.eq("status", Task.STATUS_WAITING);
            List<Task> waitingTasks = taskMapper.selectList(wrapper);
            
            int count = 0;
            for (Task task : waitingTasks) {
                String key = TASK_STATUS_KEY + task.getId();
                // 只有 Redis 中不存在时才设置（避免覆盖正在进行的抢单）
                Boolean absent = redisTemplate.opsForValue().setIfAbsent(
                    key, 
                    String.valueOf(task.getStatus()), 
                    24, TimeUnit.HOURS
                );
                if (Boolean.TRUE.equals(absent)) {
                    count++;
                }
            }
            
            System.out.println("✅ 任务状态预热完成！共预热 " + count + " 个待抢任务");
            System.out.println("========================================");
            
        } catch (Exception e) {
            System.err.println("⚠️ 任务状态预热失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
