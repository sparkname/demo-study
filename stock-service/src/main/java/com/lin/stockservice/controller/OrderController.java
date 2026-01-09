package com.lin.stockservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lin.stockservice.common.Result;
import com.lin.stockservice.dto.TaskVO;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.feign.UserFeignClient;
import com.lin.stockservice.service.TaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 订单控制器
 * 注: 在Uni-Bounty系统中，订单即任务，复用Task实体
 */
@RestController
@RequestMapping("/order")
public class OrderController {

    @Autowired
    private TaskService taskService;

    @Autowired
    private UserFeignClient userFeignClient;

    /**
     * 获取我的订单列表
     */
    @GetMapping("/my")
    public Result<Map<String, Object>> getMyOrders(
            @RequestParam(value = "current", defaultValue = "1") int current,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "status", required = false) String status,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        
        // 优先使用 Gateway 传递的用户ID，其次使用 Sa-Token
        Long userId;
        if (headerUserId != null) {
            userId = headerUserId;
        } else if (StpUtil.isLogin()) {
            userId = StpUtil.getLoginIdAsLong();
        } else {
            return Result.error("未登录");
        }
        
        // 兼容两种分页参数命名（current/page, size/pageSize）
        int actualPage = current > 1 ? current : page;
        int actualSize = size != 10 ? size : pageSize;
        
        System.out.println("📋【订单查询】userId=" + userId + ", type=" + type + ", status=" + status + ", page=" + actualPage + ", size=" + actualSize);
        
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<>();
        
        // 根据类型筛选（兼容大小写）
        String normalizedType = type != null ? type.toUpperCase() : null;
        if ("PUBLISHED".equals(normalizedType) || "published".equals(type)) {
            // 我发布的
            wrapper.eq(Task::getPublisherId, userId);
        } else if ("RECEIVED".equals(normalizedType) || "grabbed".equals(type)) {
            // 我接的
            wrapper.eq(Task::getHunterId, userId);
        } else {
            // 全部：我发布的或我接的
            wrapper.and(w -> w.eq(Task::getPublisherId, userId)
                             .or()
                             .eq(Task::getHunterId, userId));
        }
        
        // 根据状态筛选（将字符串状态转换为数字）
        if (status != null && !status.isEmpty()) {
            Integer statusCode = convertStatusToCode(status);
            if (statusCode != null) {
                wrapper.eq(Task::getStatus, statusCode);
            }
        }
        
        wrapper.orderByDesc(Task::getCreateTime);
        
        // 分页查询（使用兼容后的参数）
        Page<Task> pageParam = new Page<>(actualPage, actualSize);
        Page<Task> taskPage = taskService.page(pageParam, wrapper);
        
        // 收集所有需要查询的用户ID
        java.util.Set<Long> userIds = new java.util.HashSet<>();
        for (Task task : taskPage.getRecords()) {
            if (task.getPublisherId() != null) userIds.add(task.getPublisherId());
            if (task.getHunterId() != null) userIds.add(task.getHunterId());
        }
        
        // 批量查询用户信息（使用缓存避免重复请求）
        Map<Long, Map<String, Object>> userInfoCache = new HashMap<>();
        for (Long uid : userIds) {
            try {
                Map<String, Object> info = userFeignClient.getUserDetail(uid);
                if (info != null && Boolean.TRUE.equals(info.get("success"))) {
                    userInfoCache.put(uid, info);
                }
            } catch (Exception e) {
                System.err.println("获取用户信息失败 userId=" + uid + ": " + e.getMessage());
            }
        }
        
        // 转换为VO（添加订单页面需要的额外字段）
        final Long finalUserId = userId;
        final String finalType = normalizedType;
        List<TaskVO> voList = taskPage.getRecords().stream()
                .map(task -> {
                    TaskVO vo = taskService.toTaskVO(task);
                    
                    // 设置发布者信息
                    if (task.getPublisherId() != null && userInfoCache.containsKey(task.getPublisherId())) {
                        Map<String, Object> pubInfo = userInfoCache.get(task.getPublisherId());
                        vo.setPublisherName((String) pubInfo.get("nickname"));
                        vo.setPublisherAvatar((String) pubInfo.get("avatar"));
                    }
                    
                    // 设置接单者信息
                    if (task.getHunterId() != null && userInfoCache.containsKey(task.getHunterId())) {
                        Map<String, Object> hunterInfo = userInfoCache.get(task.getHunterId());
                        vo.setHunterName((String) hunterInfo.get("nickname"));
                        vo.setHunterAvatar((String) hunterInfo.get("avatar"));
                    }
                    
                    // 设置对方信息
                    TaskVO.CounterpartInfo counterpart = new TaskVO.CounterpartInfo();
                    if ("RECEIVED".equals(finalType)) {
                        // 我接的单，对方是发布者
                        counterpart.setId(task.getPublisherId());
                        counterpart.setNickname(vo.getPublisherName());
                        counterpart.setAvatar(vo.getPublisherAvatar());
                    } else if ("PUBLISHED".equals(finalType)) {
                        // 我发布的，对方是接单者
                        counterpart.setId(task.getHunterId());
                        counterpart.setNickname(vo.getHunterName());
                        counterpart.setAvatar(vo.getHunterAvatar());
                    } else {
                        // 全部类型，根据当前用户判断
                        if (finalUserId.equals(task.getHunterId())) {
                            // 我是接单者，对方是发布者
                            counterpart.setId(task.getPublisherId());
                            counterpart.setNickname(vo.getPublisherName());
                            counterpart.setAvatar(vo.getPublisherAvatar());
                        } else {
                            // 我是发布者，对方是接单者
                            counterpart.setId(task.getHunterId());
                            counterpart.setNickname(vo.getHunterName());
                            counterpart.setAvatar(vo.getHunterAvatar());
                        }
                    }
                    vo.setCounterpart(counterpart);
                    return vo;
                })
                .collect(Collectors.toList());
        
        Map<String, Object> data = new HashMap<>();
        data.put("records", voList);  // 后端标准格式
        data.put("list", voList);     // 前端期望格式（兼容）
        data.put("total", taskPage.getTotal());
        data.put("pages", taskPage.getPages());
        data.put("current", taskPage.getCurrent());
        
        return Result.success(data);
    }

    /**
     * 获取订单详情
     */
    @GetMapping("/{orderId}")
    public Result<TaskVO> getOrderDetail(@PathVariable("orderId") Long orderId,
                                         @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Task task = taskService.getTaskById(orderId);
        
        if (task == null) {
            return Result.error("订单不存在");
        }
        
        // 验证权限：只能查看自己相关的订单
        Long userId = headerUserId != null ? headerUserId : (StpUtil.isLogin() ? StpUtil.getLoginIdAsLong() : null);
        if (userId != null) {
            if (!userId.equals(task.getPublisherId()) && 
                !userId.equals(task.getHunterId())) {
                return Result.error("无权查看该订单");
            }
        }
        
        return Result.success(taskService.toTaskVO(task));
    }

    /**
     * 确认订单完成（发布者验收）
     */
    @PostMapping("/{orderId}/complete")
    public Result<String> completeOrder(@PathVariable("orderId") Long orderId,
                                        @RequestBody(required = false) Map<String, Object> reviewData,
                                        @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Long userId;
        if (headerUserId != null) {
            userId = headerUserId;
        } else if (StpUtil.isLogin()) {
            userId = StpUtil.getLoginIdAsLong();
        } else {
            return Result.error("未登录");
        }
        Task task = taskService.getTaskById(orderId);
        
        if (task == null) {
            return Result.error("订单不存在");
        }
        
        // 验证是否为发布者
        if (!userId.equals(task.getPublisherId())) {
            return Result.error("只有发布者可以确认完成");
        }
        
        // 验证状态：必须是待验收状态(2)
        if (task.getStatus() != Task.STATUS_PENDING) {
            return Result.error("订单状态不正确，当前状态: " + task.getStatus());
        }
        
        // 调用任务服务的确认接口
        try {
            taskService.confirmTask(orderId, userId);
            return Result.success("订单已确认完成");
        } catch (Exception e) {
            return Result.error("确认失败: " + e.getMessage());
        }
    }

    /**
     * 评价订单
     */
    @PostMapping("/{orderId}/review")
    public Result<String> reviewOrder(@PathVariable("orderId") Long orderId,
                                      @RequestBody Map<String, Object> reviewData,
                                      @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Long userId;
        if (headerUserId != null) {
            userId = headerUserId;
        } else if (StpUtil.isLogin()) {
            userId = StpUtil.getLoginIdAsLong();
        } else {
            return Result.error("未登录");
        }
        
        Task task = taskService.getTaskById(orderId);
        
        if (task == null) {
            return Result.error("订单不存在");
        }
        
        // 验证权限
        if (!userId.equals(task.getPublisherId()) && 
            !userId.equals(task.getHunterId())) {
            return Result.error("无权评价该订单");
        }
        
        // 验证状态：必须是已完成的订单(3)
        if (task.getStatus() != Task.STATUS_COMPLETED) {
            return Result.error("只能评价已完成的订单");
        }
        
        // 这里简化处理，实际应该有独立的评价表
        // 目前将评价内容存入任务的remark字段
        Integer rating = (Integer) reviewData.get("rating");
        String comment = (String) reviewData.get("comment");
        
        if (rating == null || rating < 1 || rating > 5) {
            return Result.error("评分必须在1-5之间");
        }
        
        String review = String.format("评分: %d, 评价: %s", rating, comment);
        task.setRemark(review);
        taskService.updateById(task);
        
        return Result.success("评价成功");
    }

    /**
     * 取消订单
     */
    @PostMapping("/{orderId}/cancel")
    public Result<String> cancelOrder(@PathVariable("orderId") Long orderId,
                                      @RequestBody(required = false) Map<String, String> cancelData,
                                      @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Long userId;
        if (headerUserId != null) {
            userId = headerUserId;
        } else if (StpUtil.isLogin()) {
            userId = StpUtil.getLoginIdAsLong();
        } else {
            return Result.error("未登录");
        }
        
        try {
            taskService.cancelTask(orderId, userId);
            return Result.success("订单已取消");
        } catch (Exception e) {
            return Result.error("取消失败: " + e.getMessage());
        }
    }
    
    /**
     * 将字符串状态转换为状态码
     */
    private Integer convertStatusToCode(String status) {
        if (status == null) return null;
        switch (status.toUpperCase()) {
            case "WAITING": return Task.STATUS_WAITING;          // 0 - 待抢
            case "IN_PROGRESS": return Task.STATUS_IN_PROGRESS;  // 1 - 进行中
            case "PENDING": return Task.STATUS_PENDING;          // 2 - 待验收
            case "COMPLETED": return Task.STATUS_COMPLETED;      // 3 - 已完成
            case "CANCELLED": return Task.STATUS_CANCELLED;      // 4 - 已取消
            default: return null;
        }
    }
}
