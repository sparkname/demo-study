package com.lin.stockservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.lin.stockservice.dto.TaskVO;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.service.FavoriteService;
import com.lin.stockservice.service.TaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 收藏接口控制器
 */
@RestController
@RequestMapping("/favorite")
public class FavoriteController {

    @Autowired
    private FavoriteService favoriteService;

    @Autowired
    private TaskService taskService;

    /**
     * 收藏/取消收藏任务
     * POST /favorite/{taskId}
     */
    @PostMapping("/{taskId}")
    public Map<String, Object> toggleFavorite(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        Long userId = headerUserId;
        if (userId == null) {
            try {
                userId = StpUtil.getLoginIdAsLong();
            } catch (Exception e) {
                result.put("success", false);
                result.put("message", "请先登录");
                return result;
            }
        }

        try {
            boolean isFavorited = favoriteService.isFavorited(userId, taskId);

            if (isFavorited) {
                favoriteService.removeFavorite(userId, taskId);
                result.put("success", true);
                result.put("message", "已取消收藏");
                result.put("favorited", false);
            } else {
                favoriteService.addFavorite(userId, taskId);
                result.put("success", true);
                result.put("message", "收藏成功");
                result.put("favorited", true);
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "操作失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 检查任务是否已收藏
     * GET /favorite/{taskId}/check
     */
    @GetMapping("/{taskId}/check")
    public Map<String, Object> checkFavorite(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        Long userId = headerUserId;
        if (userId == null) {
            try {
                userId = StpUtil.getLoginIdAsLong();
            } catch (Exception e) {
                result.put("success", true);
                result.put("favorited", false);
                return result;
            }
        }

        boolean favorited = favoriteService.isFavorited(userId, taskId);
        result.put("success", true);
        result.put("favorited", favorited);

        return result;
    }

    /**
     * 获取我的收藏列表
     * GET /favorite/list
     */
    @GetMapping("/list")
    public Map<String, Object> getMyFavorites(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        Long userId = headerUserId;
        if (userId == null) {
            try {
                userId = StpUtil.getLoginIdAsLong();
            } catch (Exception e) {
                result.put("success", false);
                result.put("message", "请先登录");
                return result;
            }
        }

        try {
            List<Task> tasks = favoriteService.getMyFavorites(userId);

            // 转换为 VO
            List<TaskVO> taskVOs = tasks.stream()
                    .map(taskService::toTaskVO)
                    .collect(Collectors.toList());

            result.put("success", true);
            result.put("data", taskVOs);
            result.put("total", taskVOs.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取收藏列表失败");
        }

        return result;
    }

    /**
     * 获取收藏数量
     * GET /favorite/count
     */
    @GetMapping("/count")
    public Map<String, Object> getFavoriteCount(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        Long userId = headerUserId;
        if (userId == null) {
            try {
                userId = StpUtil.getLoginIdAsLong();
            } catch (Exception e) {
                result.put("success", true);
                result.put("count", 0);
                return result;
            }
        }

        int count = favoriteService.getFavoriteCount(userId);
        result.put("success", true);
        result.put("count", count);

        return result;
    }
}
