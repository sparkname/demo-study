package com.lin.stockservice.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lin.stockservice.entity.CircleComment;
import com.lin.stockservice.entity.CirclePost;
import com.lin.stockservice.service.CircleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 🛡️ 社区圈子控制器
 * 提供失物招领、红黑榜、经验分享等功能
 */
@RestController
@RequestMapping("/circle")
public class CircleController {

    @Autowired
    private CircleService circleService;

    /**
     * 获取帖子列表
     * 
     * @param page 页码
     * @param size 每页数量
     * @param type 帖子类型：LOST_FOUND/WARNING/EXPERIENCE
     */
    @GetMapping("/posts")
    public Map<String, Object> getPostList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String type) {

        Map<String, Object> result = new HashMap<>();

        try {
            Page<CirclePost> postPage = circleService.getPostList(page, size, type);

            result.put("success", true);
            result.put("list", postPage.getRecords());
            result.put("total", postPage.getTotal());
            result.put("page", page);
            result.put("size", size);
            result.put("pages", postPage.getPages());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取帖子列表失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取帖子详情
     */
    @GetMapping("/posts/{id}")
    public Map<String, Object> getPostDetail(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {

        Map<String, Object> result = new HashMap<>();

        try {
            CirclePost post = circleService.getPostDetail(id, userId);

            if (post == null) {
                result.put("success", false);
                result.put("message", "帖子不存在或已删除");
                return result;
            }

            result.put("success", true);
            result.put("post", post);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取帖子详情失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 发布帖子
     */
    @PostMapping("/posts")
    public Map<String, Object> createPost(
            @RequestBody CirclePost post,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {

        Map<String, Object> result = new HashMap<>();

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        // 参数校验
        if (post.getTitle() == null || post.getTitle().trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "标题不能为空");
            return result;
        }

        if (post.getType() == null || post.getType().trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "请选择帖子类型");
            return result;
        }

        try {
            CirclePost created = circleService.createPost(userId, post);
            result.put("success", true);
            result.put("message", "发布成功");
            result.put("post", created);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "发布失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 更新帖子
     */
    @PutMapping("/posts/{id}")
    public Map<String, Object> updatePost(
            @PathVariable Long id,
            @RequestBody CirclePost post,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {

        Map<String, Object> result = new HashMap<>();

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            boolean success = circleService.updatePost(id, userId, post);
            if (success) {
                result.put("success", true);
                result.put("message", "更新成功");
            } else {
                result.put("success", false);
                result.put("message", "更新失败，帖子不存在或无权限");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "更新失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 删除帖子
     */
    @DeleteMapping("/posts/{id}")
    public Map<String, Object> deletePost(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {

        Map<String, Object> result = new HashMap<>();

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            boolean success = circleService.deletePost(id, userId);
            if (success) {
                result.put("success", true);
                result.put("message", "删除成功");
            } else {
                result.put("success", false);
                result.put("message", "删除失败，帖子不存在或无权限");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "删除失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 标记帖子为已解决
     */
    @PostMapping("/posts/{id}/resolve")
    public Map<String, Object> resolvePost(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {

        Map<String, Object> result = new HashMap<>();

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            boolean success = circleService.markResolved(id, userId);
            if (success) {
                result.put("success", true);
                result.put("message", "已标记为已解决");
            } else {
                result.put("success", false);
                result.put("message", "操作失败");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "操作失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 点赞/取消点赞
     */
    @PostMapping("/posts/{id}/like")
    public Map<String, Object> toggleLike(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {

        Map<String, Object> result = new HashMap<>();

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            Map<String, Object> likeResult = circleService.toggleLike(id, userId);
            result.put("success", true);
            result.putAll(likeResult);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "操作失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取评论列表
     */
    @GetMapping("/posts/{id}/comments")
    public Map<String, Object> getComments(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();

        try {
            List<CircleComment> comments = circleService.getComments(id);
            result.put("success", true);
            result.put("comments", comments);
            result.put("total", comments.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取评论失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 添加评论
     */
    @PostMapping("/posts/{id}/comments")
    public Map<String, Object> addComment(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {

        Map<String, Object> result = new HashMap<>();

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        String content = (String) body.get("content");
        if (content == null || content.trim().isEmpty()) {
            result.put("success", false);
            result.put("message", "评论内容不能为空");
            return result;
        }

        Long parentId = body.get("parentId") != null ? Long.valueOf(body.get("parentId").toString()) : null;
        Long replyToUserId = body.get("replyToUserId") != null ? Long.valueOf(body.get("replyToUserId").toString())
                : null;

        try {
            CircleComment comment = circleService.addComment(id, userId, content.trim(), parentId, replyToUserId);
            result.put("success", true);
            result.put("message", "评论成功");
            result.put("comment", comment);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "评论失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取我的帖子
     */
    @GetMapping("/my/posts")
    public Map<String, Object> getMyPosts(
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {

        Map<String, Object> result = new HashMap<>();

        if (userId == null) {
            result.put("success", false);
            result.put("message", "请先登录");
            return result;
        }

        try {
            List<CirclePost> posts = circleService.getUserPosts(userId);
            result.put("success", true);
            result.put("list", posts);
            result.put("total", posts.size());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取帖子类型列表
     */
    @GetMapping("/types")
    public Map<String, Object> getTypes() {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("types", List.of(
                Map.of("value", "LOST_FOUND", "label", "失物招领", "icon", "🔍"),
                Map.of("value", "WARNING", "label", "避雷/红黑榜", "icon", "⚠️"),
                Map.of("value", "EXPERIENCE", "label", "经验分享", "icon", "💡")));
        return result;
    }

    /**
     * 获取帖子统计
     */
    @GetMapping("/stats")
    public Map<String, Object> getStats() {
        Map<String, Object> result = new HashMap<>();
        try {
            result.put("success", true);
            result.put("stats", circleService.getPostStats());
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "获取统计失败: " + e.getMessage());
        }
        return result;
    }
}
