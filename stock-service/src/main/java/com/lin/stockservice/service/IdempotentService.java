package com.lin.stockservice.service;

import com.lin.stockservice.entity.MessageConsumeRecord;
import com.lin.stockservice.mapper.MessageConsumeRecordMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

/**
 * 消息幂等性服务
 * 
 * 双重保障策略：
 * 1. Redis Set 快速去重（高性能）
 * 2. MySQL 唯一索引兜底（持久化保障）
 */
@Service
public class IdempotentService {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private MessageConsumeRecordMapper recordMapper;

    // Redis 去重 Key 前缀
    private static final String IDEMPOTENT_KEY_PREFIX = "msg:consumed:";
    // 过期时间（24小时）
    private static final long EXPIRE_HOURS = 24;

    /**
     * 检查消息是否已消费（快速检查）
     * 
     * @param topic 消息主题
     * @param consumerGroup 消费者组
     * @param messageId 消息ID
     * @return true-已消费（应该跳过），false-未消费（可以处理）
     */
    public boolean isMessageConsumed(String topic, String consumerGroup, String messageId) {
        String key = buildRedisKey(topic, consumerGroup);
        Boolean isMember = redisTemplate.opsForSet().isMember(key, messageId);
        return isMember != null && isMember;
    }

    /**
     * 尝试标记消息开始消费
     * 使用 Redis SADD 的原子性保证并发安全
     * 
     * @param topic 消息主题
     * @param consumerGroup 消费者组
     * @param messageId 消息ID
     * @return true-成功标记（首次消费），false-已被其他线程处理
     */
    public boolean tryMarkConsuming(String topic, String consumerGroup, String messageId) {
        String key = buildRedisKey(topic, consumerGroup);
        Long added = redisTemplate.opsForSet().add(key, messageId);
        
        // 设置/刷新过期时间
        redisTemplate.expire(key, EXPIRE_HOURS, TimeUnit.HOURS);
        
        return added != null && added > 0;
    }

    /**
     * 消费成功后，持久化记录到数据库
     * 
     * @param topic 消息主题
     * @param consumerGroup 消费者组
     * @param messageId 消息ID
     */
    @Transactional
    public void markConsumeSuccess(String topic, String consumerGroup, String messageId) {
        // 检查数据库中是否已存在
        int count = recordMapper.checkMessageConsumed(messageId, topic, consumerGroup);
        if (count > 0) {
            return;
        }
        
        // 插入消费记录
        MessageConsumeRecord record = new MessageConsumeRecord();
        record.setMessageId(messageId);
        record.setTopic(topic);
        record.setConsumerGroup(consumerGroup);
        record.setConsumeStatus(1); // 成功
        
        try {
            recordMapper.insert(record);
        } catch (Exception e) {
            // 唯一索引冲突，说明已被其他进程处理，忽略
            System.out.println("⚠️ 消息记录已存在（并发场景），messageId: " + messageId);
        }
    }

    /**
     * 消费失败时，从 Redis 中移除标记（允许重试）
     * 
     * @param topic 消息主题
     * @param consumerGroup 消费者组
     * @param messageId 消息ID
     */
    public void removeConsumeMarker(String topic, String consumerGroup, String messageId) {
        String key = buildRedisKey(topic, consumerGroup);
        redisTemplate.opsForSet().remove(key, messageId);
    }

    /**
     * 构建 Redis Key
     */
    private String buildRedisKey(String topic, String consumerGroup) {
        return IDEMPOTENT_KEY_PREFIX + topic + ":" + consumerGroup;
    }
}
