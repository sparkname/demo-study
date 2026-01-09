package com.lin.stockservice.listener;

import com.lin.stockservice.service.IdempotentService;
import com.lin.stockservice.service.TaskStatusService;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * ★★★ 抢单消息监听器 ★★★
 * 
 * 异步处理抢单成功后的数据库持久化
 * 实现 Redis 抢单 -> MQ 消息 -> MySQL 持久化的最终一致性
 * 
 * 消息格式: taskId:hunterId:timestamp
 * 
 * 🔐 幂等性保障：
 * 1. 使用 IdempotentService 实现 Redis + MySQL 双重去重
 * 2. 使用 TaskStatusService 带状态校验的更新
 * 3. 状态变更日志记录
 */
@Component
@RocketMQMessageListener(topic = "TASK_GRABBED", consumerGroup = "task-grab-group")
public class TaskGrabListener implements RocketMQListener<String> {

    private static final String TOPIC = "TASK_GRABBED";
    private static final String CONSUMER_GROUP = "task-grab-group";

    @Autowired
    private IdempotentService idempotentService;

    @Autowired
    private TaskStatusService taskStatusService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onMessage(String msg) {
        System.out.println("📦 收到抢单消息: " + msg);

        try {
            // 解析消息: taskId:hunterId:timestamp
            String[] parts = msg.split(":");
            if (parts.length < 3) {
                System.out.println("❌ 消息格式错误: " + msg);
                return;
            }
            
            Long taskId = Long.parseLong(parts[0]);
            Long hunterId = Long.parseLong(parts[1]);
            String timestamp = parts[2];
            
            // 生成唯一消息ID
            String messageId = taskId + ":" + hunterId + ":" + timestamp;
            
            // ============ 幂等性检查 ============
            // 快速检查：是否已被处理
            if (idempotentService.isMessageConsumed(TOPIC, CONSUMER_GROUP, messageId)) {
                System.out.println("⚠️ 消息已处理过（快速检查），跳过重复消费，消息ID: " + messageId);
                return;
            }
            
            // 尝试获取消费权：原子操作，防止并发
            if (!idempotentService.tryMarkConsuming(TOPIC, CONSUMER_GROUP, messageId)) {
                System.out.println("⚠️ 消息正在被其他进程处理，跳过，消息ID: " + messageId);
                return;
            }
            
            try {
                // ============ 执行业务逻辑（带状态校验和日志） ============
                boolean success = taskStatusService.grabTaskWithLog(taskId, hunterId);
                
                if (success) {
                    // 持久化消费记录到数据库
                    idempotentService.markConsumeSuccess(TOPIC, CONSUMER_GROUP, messageId);
                    System.out.println("✅ 抢单数据已持久化到 MySQL（含状态日志），任务ID: " + taskId + "，猎人ID: " + hunterId);
                } else {
                    System.out.println("⚠️ 任务状态不符合抢单条件，跳过持久化，任务ID: " + taskId);
                }
                
            } catch (Exception e) {
                // 业务处理失败，移除标记，允许重试
                idempotentService.removeConsumeMarker(TOPIC, CONSUMER_GROUP, messageId);
                throw e;
            }
            
        } catch (NumberFormatException e) {
            System.out.println("❌ 消息解析异常: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("❌ 抢单消息处理异常: " + e.getMessage());
            e.printStackTrace();
            // 抛出异常，让 RocketMQ 进行重试
            throw new RuntimeException("消息处理失败，需要重试", e);
        }
    }
}