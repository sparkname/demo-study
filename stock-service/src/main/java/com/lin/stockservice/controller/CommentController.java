package com.lin.stockservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.lin.stockservice.entity.TaskComment;
import com.lin.stockservice.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 任务评论控制器
 * 支持多层嵌套回复
 */
@RestController
@RequestMapping("/task")
public class CommentController {

    @Autowired
    private CommentService commentService;

    /**
     * 获取任务评论列表（树形结构）
     * GET /task/{taskId}/comments?page=1&size=10
     */
    @GetMapping("/{taskId}/comments")
    public Map<String, Object> getComments(
            @PathVariable("taskId") Long taskId,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "format", defaultValue = "tree") String format) {

        Map<String, Object> result = new HashMap<>();

        try {
            Map<String, Object> data;
            if ("flat".equals(format)) {
                // 扁平结构（适合简单列表展示）
                data = commentService.getCommentsFlatList(taskId, page, size);
            } else {
                // 树形结构（默认，支持嵌套展示）
                data = commentService.getCommentsByTaskId(taskId, page, size);
            }

            result.put("success", true);
            result.put("data", data);

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取评论失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取任务评论数量
     * GET /task/{taskId}/comments/count
     */
    @GetMapping("/{taskId}/comments/count")
    public Map<String, Object> getCommentCount(@PathVariable("taskId") Long taskId) {
        Map<String, Object> result = new HashMap<>();

        try {
            int count = commentService.getCommentCount(taskId);
            result.put("success", true);
            result.put("count", count);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取评论数量失败");
        }

        return result;
    }

    /**
     * 发表评论
     * POST /task/{taskId}/comment
     * Body: { "content": "评论内容", "parentId": null/评论ID }
     */
    @PostMapping("/{taskId}/comment")
    public Map<String, Object> addComment(
            @PathVariable("taskId") Long taskId,
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        // 获取当前用户ID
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

        // 获取评论内容
        String content = (String) body.get("content");
        if (content == null || content.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "评论内容不能为空");
            return result;
        }

        // 限制评论长度
        if (content.length() > 500) {
            result.put("success", false);
            result.put("message", "评论内容不能超过500字");
            return result;
        }

        // 获取父评论ID（回复时传递）
        Long parentId = null;
        Object parentIdObj = body.get("parentId");
        if (parentIdObj != null) {
            if (parentIdObj instanceof Number) {
                parentId = ((Number) parentIdObj).longValue();
            } else if (parentIdObj instanceof String && !((String) parentIdObj).isEmpty()) {
                try {
                    parentId = Long.parseLong((String) parentIdObj);
                } catch (NumberFormatException e) {
                    // 忽略
                }
            }
        }

        try {
            TaskComment comment = commentService.addComment(taskId, userId, content.trim(), parentId);

            result.put("success", true);
            result.put("message", parentId != null ? "回复成功" : "评论成功");
            result.put("data", comment);

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "评论失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 删除评论
     * DELETE /task/comment/{commentId}
     */
    @DeleteMapping("/comment/{commentId}")
    public Map<String, Object> deleteComment(
            @PathVariable("commentId") Long commentId,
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
            boolean success = commentService.deleteComment(commentId, userId);

            if (success) {
                result.put("success", true);
                result.put("message", "删除成功");
            } else {
                result.put("success", false);
                result.put("message", "删除失败，评论不存在或无权限");
            }

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "删除失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 点赞评论
     * POST /task/comment/{commentId}/like
     */
    @PostMapping("/comment/{commentId}/like")
    public Map<String, Object> likeComment(@PathVariable("commentId") Long commentId) {
        Map<String, Object> result = new HashMap<>();

        try {
            boolean success = commentService.likeComment(commentId);

            if (success) {
                result.put("success", true);
                result.put("message", "点赞成功");
            } else {
                result.put("success", false);
                result.put("message", "点赞失败");
            }

        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "点赞失败: " + e.getMessage());
        }

        return result;
    }
}
