package com.lin.stockservice.listener;

import com.lin.stockservice.entity.Task;
import com.lin.stockservice.mapper.TaskMapper;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * ★★★ 抢单消息监听器 ★★★
 * 
 * 异步处理抢单成功后的数据库持久化
 * 实现 Redis 抢单 -> MQ 消息 -> MySQL 持久化的最终一致性
 * 
 * 消息格式: taskId:hunterId:timestamp
 */
@Component
@RocketMQMessageListener(topic = "TASK_GRABBED", consumerGroup = "task-grab-group")
public class TaskGrabListener implements RocketMQListener<String> {

    @Autowired
    private TaskMapper taskMapper;

    @Override
    public void onMessage(String msg) {
        System.out.println("📦 收到抢单消息: " + msg);

        try {
            // 解析消息: taskId:hunterId:timestamp
            String[] parts = msg.split(":");
            Long taskId = Long.parseLong(parts[0]);
            Long hunterId = Long.parseLong(parts[1]);
            
            // 更新数据库
            Task task = taskMapper.selectById(taskId);
            if (task != null && task.getStatus() == Task.STATUS_WAITING) {
                task.setHunterId(hunterId);
                task.setStatus(Task.STATUS_IN_PROGRESS);
                task.setGrabTime(LocalDateTime.now());
                taskMapper.updateById(task);
                System.out.println("✅ 抢单数据已持久化到 MySQL，任务ID: " + taskId + "，猎人ID: " + hunterId);
            } else {
                System.out.println("⚠️ 任务状态已变更，跳过持久化，任务ID: " + taskId);
            }
            
        } catch (Exception e) {
            System.out.println("❌ 抢单消息处理异常: " + e.getMessage());
            e.printStackTrace();
            // 这里可以考虑重试或发送到死信队列
        }
    }
}