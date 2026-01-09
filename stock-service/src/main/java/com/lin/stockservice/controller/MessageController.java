package com.lin.stockservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.lin.stockservice.common.Result;
import com.lin.stockservice.entity.Message;
import com.lin.stockservice.service.MessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 消息通知控制器
 */
@RestController
@RequestMapping("/message")
public class MessageController {

    @Autowired
    private MessageService messageService;

    /**
     * 获取消息列表
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> getMessageList(
            @RequestParam(value = "isRead", required = false) Boolean isRead) {
        
        if (!StpUtil.isLogin()) {
            return Result.error("未登录");
        }
        
        Long userId = StpUtil.getLoginIdAsLong();
        List<Message> messages = messageService.getUserMessages(userId, isRead);
        long unreadCount = messageService.getUnreadCount(userId);
        
        Map<String, Object> data = new HashMap<>();
        data.put("messages", messages);
        data.put("unreadCount", unreadCount);
        data.put("total", messages.size());
        
        return Result.success(data);
    }

    /**
     * 标记消息为已读
     */
    @PostMapping("/read")
    public Result<String> markAsRead(@RequestBody Map<String, Object> params) {
        if (!StpUtil.isLogin()) {
            return Result.error("未登录");
        }
        
        Long userId = StpUtil.getLoginIdAsLong();
        
        // 如果提供了messageId，标记单条消息
        if (params.containsKey("messageId")) {
            Long messageId = Long.valueOf(params.get("messageId").toString());
            messageService.markAsRead(messageId, userId);
            return Result.success("消息已标记为已读");
        }
        
        // 如果没有提供messageId，标记全部消息为已读
        if (Boolean.TRUE.equals(params.get("all"))) {
            messageService.markAllAsRead(userId);
            return Result.success("所有消息已标记为已读");
        }
        
        return Result.error("请提供messageId或设置all为true");
    }

    /**
     * 删除消息
     */
    @DeleteMapping("/{messageId}")
    public Result<String> deleteMessage(@PathVariable("messageId") Long messageId) {
        if (!StpUtil.isLogin()) {
            return Result.error("未登录");
        }
        
        Long userId = StpUtil.getLoginIdAsLong();
        boolean success = messageService.deleteMessage(messageId, userId);
        
        if (success) {
            return Result.success("消息已删除");
        } else {
            return Result.error("删除失败");
        }
    }

    /**
     * 获取未读消息数量
     */
    @GetMapping("/unread-count")
    public Result<Map<String, Long>> getUnreadCount() {
        if (!StpUtil.isLogin()) {
            return Result.error("未登录");
        }
        
        Long userId = StpUtil.getLoginIdAsLong();
        long count = messageService.getUnreadCount(userId);
        
        Map<String, Long> data = new HashMap<>();
        data.put("count", count);
        
        return Result.success(data);
    }

    /**
     * 发送私聊消息
     */
    @PostMapping("/private/send")
    public Result<Map<String, Object>> sendPrivateMessage(@RequestBody Map<String, Object> params) {
        if (!StpUtil.isLogin()) {
            return Result.error("未登录");
        }
        
        Long senderId = StpUtil.getLoginIdAsLong();
        Long targetUserId = Long.valueOf(params.get("targetUserId").toString());
        String content = (String) params.get("content");
        Long taskId = params.get("taskId") != null ? Long.valueOf(params.get("taskId").toString()) : null;
        
        if (content == null || content.trim().isEmpty()) {
            return Result.error("消息内容不能为空");
        }
        
        // 创建私聊消息
        Message message = new Message();
        message.setUserId(targetUserId);  // 接收者
        message.setType("PRIVATE");
        message.setTitle("私聊消息");
        message.setContent(content);
        message.setRelatedId(taskId);
        message.setIsRead(false);
        message.setCreateTime(java.time.LocalDateTime.now());
        
        // 保存额外信息到 content JSON 中
        String fullContent = String.format("{\"senderId\":%d,\"content\":\"%s\",\"taskId\":%s}", 
            senderId, content.replace("\"", "\\\""), taskId);
        message.setContent(fullContent);
        
        messageService.save(message);
        
        Map<String, Object> data = new HashMap<>();
        data.put("id", message.getId());
        data.put("senderId", senderId);
        data.put("receiverId", targetUserId);
        data.put("content", content);
        data.put("createTime", message.getCreateTime());
        
        return Result.success("发送成功", data);
    }

    /**
     * 获取私聊对话
     */
    @GetMapping("/private/conversation")
    public Result<Map<String, Object>> getConversation(
            @RequestParam("otherUserId") Long otherUserId,
            @RequestParam(value = "taskId", required = false) Long taskId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "pageSize", defaultValue = "50") int pageSize) {
        
        if (!StpUtil.isLogin()) {
            return Result.error("未登录");
        }
        
        Long currentUserId = StpUtil.getLoginIdAsLong();
        
        // 获取双方的私聊消息
        List<Message> allMessages = messageService.list(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Message>()
                .eq(Message::getType, "PRIVATE")
                .and(w -> w
                    .eq(Message::getUserId, currentUserId)
                    .or()
                    .eq(Message::getUserId, otherUserId))
                .orderByAsc(Message::getCreateTime)
        );
        
        // 解析并过滤消息
        List<Map<String, Object>> messages = new java.util.ArrayList<>();
        for (Message msg : allMessages) {
            try {
                // 解析 JSON content
                String content = msg.getContent();
                if (content.startsWith("{")) {
                    com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                    Map<String, Object> parsed = mapper.readValue(content, Map.class);
                    Long senderId = Long.valueOf(parsed.get("senderId").toString());
                    
                    // 只返回双方之间的消息
                    if ((senderId.equals(currentUserId) && msg.getUserId().equals(otherUserId)) ||
                        (senderId.equals(otherUserId) && msg.getUserId().equals(currentUserId))) {
                        
                        Map<String, Object> msgData = new HashMap<>();
                        msgData.put("id", msg.getId());
                        msgData.put("senderId", senderId);
                        msgData.put("receiverId", msg.getUserId());
                        msgData.put("content", parsed.get("content"));
                        msgData.put("createTime", msg.getCreateTime());
                        messages.add(msgData);
                    }
                }
            } catch (Exception e) {
                // 忽略解析错误
            }
        }
        
        // 标记已读
        for (Message msg : allMessages) {
            if (msg.getUserId().equals(currentUserId) && !msg.getIsRead()) {
                msg.setIsRead(true);
                msg.setReadTime(java.time.LocalDateTime.now());
                messageService.updateById(msg);
            }
        }
        
        Map<String, Object> data = new HashMap<>();
        data.put("list", messages);
        data.put("total", messages.size());
        
        return Result.success(data);
    }
}
