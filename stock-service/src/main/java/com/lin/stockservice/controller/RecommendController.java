package com.lin.stockservice.controller;

import com.lin.stockservice.entity.Task;
import com.lin.stockservice.entity.UserTaskBehavior;
import com.lin.stockservice.service.RecommendService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 任务推荐 API
 * 基于用户行为的个性化推荐
 */
@RestController
@RequestMapping("/recommend")
public class RecommendController {

    @Autowired
    private RecommendService recommendService;

    /**
     * 获取个性化推荐任务
     * 
     * @param headerUserId 当前用户ID（从网关传递）
     * @param limit        推荐数量，默认10
     */
    @GetMapping("/tasks")
    public Map<String, Object> getRecommendedTasks(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {

        Map<String, Object> result = new HashMap<>();

        try {
            if (limit > 50) {
                limit = 50;
            }

            List<Task> tasks = recommendService.getRecommendedTasks(headerUserId, limit);

            // 转换为 VO
            List<Map<String, Object>> taskList = tasks.stream().map(task -> {
                Map<String, Object> vo = new HashMap<>();
                vo.put("id", task.getId());
                vo.put("publisherId", task.getPublisherId());
                vo.put("title", task.getTitle());
                vo.put("description", task.getDescription());
                vo.put("category", task.getCategory());
                vo.put("bounty", task.getBounty());
                vo.put("status", task.getStatus());
                vo.put("deadline", task.getDeadline());
                vo.put("location", task.getLocation());
                vo.put("imageUrl", task.getImageUrl());
                vo.put("createTime", task.getCreateTime());
                vo.put("recommendReason", getRecommendReason(task.getCategory()));
                return vo;
            }).collect(Collectors.toList());

            result.put("code", 200);
            result.put("msg", "success");
            result.put("data", taskList);
            result.put("total", taskList.size());
            result.put("isPersonalized", headerUserId != null);

        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "获取推荐失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取热门任务（无需登录）
     */
    @GetMapping("/hot")
    public Map<String, Object> getHotTasks(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {

        Map<String, Object> result = new HashMap<>();

        try {
            List<Task> tasks = recommendService.getHotTasks(Math.min(limit, 50));

            List<Map<String, Object>> taskList = tasks.stream().map(task -> {
                Map<String, Object> vo = new HashMap<>();
                vo.put("id", task.getId());
                vo.put("title", task.getTitle());
                vo.put("category", task.getCategory());
                vo.put("bounty", task.getBounty());
                vo.put("location", task.getLocation());
                vo.put("createTime", task.getCreateTime());
                return vo;
            }).collect(Collectors.toList());

            result.put("code", 200);
            result.put("msg", "success");
            result.put("data", taskList);

        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "获取热门任务失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 记录用户行为（浏览、点击等）
     */
    @PostMapping("/behavior")
    public Map<String, Object> recordBehavior(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId,
            @RequestBody Map<String, Object> body) {

        Map<String, Object> result = new HashMap<>();

        if (headerUserId == null) {
            result.put("code", 401);
            result.put("msg", "未登录");
            return result;
        }

        try {
            Long taskId = Long.parseLong(body.get("taskId").toString());
            String behaviorType = (String) body.get("behaviorType");
            String category = (String) body.getOrDefault("category", null);

            // 验证行为类型
            if (!isValidBehaviorType(behaviorType)) {
                result.put("code", 400);
                result.put("msg", "无效的行为类型");
                return result;
            }

            recommendService.recordBehavior(headerUserId, taskId, behaviorType, category);

            result.put("code", 200);
            result.put("msg", "success");

        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "记录失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取用户偏好分析
     */
    @GetMapping("/preferences")
    public Map<String, Object> getUserPreferences(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        if (headerUserId == null) {
            result.put("code", 401);
            result.put("msg", "未登录");
            return result;
        }

        try {
            List<Map<String, Object>> preferences = recommendService.getUserPreferences(headerUserId);

            result.put("code", 200);
            result.put("msg", "success");
            result.put("data", preferences);

        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "获取偏好失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 刷新推荐缓存
     */
    @PostMapping("/refresh")
    public Map<String, Object> refreshRecommendations(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        if (headerUserId != null) {
            recommendService.clearUserCache(headerUserId);
        }

        result.put("code", 200);
        result.put("msg", "缓存已刷新");

        return result;
    }

    // ============ 辅助方法 ============

    private boolean isValidBehaviorType(String type) {
        return UserTaskBehavior.BEHAVIOR_VIEW.equals(type) ||
                UserTaskBehavior.BEHAVIOR_CLICK.equals(type) ||
                UserTaskBehavior.BEHAVIOR_FAVORITE.equals(type) ||
                UserTaskBehavior.BEHAVIOR_GRAB.equals(type) ||
                UserTaskBehavior.BEHAVIOR_COMPLETE.equals(type);
    }

    private String getRecommendReason(String category) {
        if (category == null)
            return "为你推荐";

        switch (category) {
            case "DELIVERY":
            case "EXPRESS":
                return "你经常接快递任务";
            case "ERRAND":
            case "FOOD":
                return "你擅长跑腿任务";
            case "PRINT":
                return "你喜欢打印文件任务";
            case "TUTOR":
                return "你可能对辅导感兴趣";
            default:
                return "猜你喜欢";
        }
    }
}
