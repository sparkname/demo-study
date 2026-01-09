package com.lin.stockservice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.stockservice.entity.Message;
import com.lin.stockservice.mapper.MessageMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息服务
 */
@Service
public class MessageService extends ServiceImpl<MessageMapper, Message> {

    /**
     * 创建消息
     */
    public void createMessage(Long userId, String type, String title, String content, Long relatedId) {
        Message message = new Message();
        message.setUserId(userId);
        message.setType(type);
        message.setTitle(title);
        message.setContent(content);
        message.setRelatedId(relatedId);
        message.setIsRead(false);
        message.setCreateTime(LocalDateTime.now());
        save(message);
    }

    /**
     * 获取用户消息列表
     */
    public List<Message> getUserMessages(Long userId, Boolean isRead) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getUserId, userId);
        
        if (isRead != null) {
            wrapper.eq(Message::getIsRead, isRead);
        }
        
        wrapper.orderByDesc(Message::getCreateTime);
        return list(wrapper);
    }

    /**
     * 标记消息为已读
     */
    public void markAsRead(Long messageId, Long userId) {
        Message message = getById(messageId);
        if (message != null && message.getUserId().equals(userId)) {
            message.setIsRead(true);
            message.setReadTime(LocalDateTime.now());
            updateById(message);
        }
    }

    /**
     * 标记所有消息为已读
     */
    public void markAllAsRead(Long userId) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getUserId, userId)
               .eq(Message::getIsRead, false);
        
        List<Message> messages = list(wrapper);
        LocalDateTime now = LocalDateTime.now();
        
        for (Message message : messages) {
            message.setIsRead(true);
            message.setReadTime(now);
        }
        
        updateBatchById(messages);
    }

    /**
     * 获取未读消息数量
     */
    public long getUnreadCount(Long userId) {
        LambdaQueryWrapper<Message> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Message::getUserId, userId)
               .eq(Message::getIsRead, false);
        return count(wrapper);
    }

    /**
     * 删除消息
     */
    public boolean deleteMessage(Long messageId, Long userId) {
        Message message = getById(messageId);
        if (message != null && message.getUserId().equals(userId)) {
            return removeById(messageId);
        }
        return false;
    }
}
