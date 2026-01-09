package com.lin.stockservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;

import java.time.LocalDateTime;

/**
 * 消息消费记录实体
 * 用于实现消息消费的幂等性
 */
@TableName("message_consume_record")
public class MessageConsumeRecord {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    @TableField("message_id")
    private String messageId;       // 消息唯一ID
    
    private String topic;           // 消息主题
    
    @TableField("consumer_group")
    private String consumerGroup;   // 消费者组
    
    @TableField("consume_status")
    private Integer consumeStatus;  // 消费状态：1-成功，0-失败
    
    @TableField("create_time")
    private LocalDateTime createTime;
    
    @TableField("update_time")
    private LocalDateTime updateTime;

    // ============ Getters & Setters ============
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMessageId() { return messageId; }
    public void setMessageId(String messageId) { this.messageId = messageId; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public String getConsumerGroup() { return consumerGroup; }
    public void setConsumerGroup(String consumerGroup) { this.consumerGroup = consumerGroup; }

    public Integer getConsumeStatus() { return consumeStatus; }
    public void setConsumeStatus(Integer consumeStatus) { this.consumeStatus = consumeStatus; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }

    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }
}
