package com.lin.stockservice.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.stockservice.entity.CircleComment;
import com.lin.stockservice.entity.CircleLike;
import com.lin.stockservice.entity.CirclePost;
import com.lin.stockservice.feign.UserFeignClient;
import com.lin.stockservice.mapper.CircleCommentMapper;
import com.lin.stockservice.mapper.CircleLikeMapper;
import com.lin.stockservice.mapper.CirclePostMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 社区帖子服务
 */
@Service
public class CircleService extends ServiceImpl<CirclePostMapper, CirclePost> {

    @Autowired
    private CirclePostMapper postMapper;

    @Autowired
    private CircleCommentMapper commentMapper;

    @Autowired
    private CircleLikeMapper likeMapper;

    @Autowired
    private UserFeignClient userFeignClient;

    /**
     * 获取帖子列表（分页）
     */
    public Page<CirclePost> getPostList(int page, int size, String type) {
        Page<CirclePost> pageParam = new Page<>(page, size);
        QueryWrapper<CirclePost> wrapper = new QueryWrapper<>();
        wrapper.eq("status", CirclePost.STATUS_ACTIVE);
        if (type != null && !type.isEmpty()) {
            wrapper.eq("type", type);
        }
        wrapper.orderByDesc("is_top", "create_time");

        Page<CirclePost> result = postMapper.selectPage(pageParam, wrapper);

        // 填充作者信息
        for (CirclePost post : result.getRecords()) {
            fillAuthorInfo(post);
        }

        return result;
    }

    /**
     * 获取帖子详情
     */
    public CirclePost getPostDetail(Long postId, Long currentUserId) {
        CirclePost post = postMapper.selectById(postId);
        if (post == null || post.getStatus() == CirclePost.STATUS_DELETED) {
            return null;
        }

        // 增加浏览量
        postMapper.incrementViewCount(postId);
        post.setViewCount(post.getViewCount() + 1);

        // 填充作者信息
        fillAuthorInfo(post);

        // 检查当前用户是否已点赞
        if (currentUserId != null) {
            post.setIsLiked(likeMapper.checkLiked(postId, currentUserId) > 0);
        } else {
            post.setIsLiked(false);
        }

        return post;
    }

    /**
     * 发布帖子
     */
    public CirclePost createPost(Long userId, CirclePost post) {
        post.setUserId(userId);
        post.setStatus(CirclePost.STATUS_ACTIVE);
        post.setViewCount(0);
        post.setLikeCount(0);
        post.setCommentCount(0);
        post.setIsTop(0);
        post.setCreateTime(LocalDateTime.now());
        post.setUpdateTime(LocalDateTime.now());
        postMapper.insert(post);
        return post;
    }

    /**
     * 更新帖子
     */
    public boolean updatePost(Long postId, Long userId, CirclePost updateData) {
        CirclePost existing = postMapper.selectById(postId);
        if (existing == null || !existing.getUserId().equals(userId)) {
            return false;
        }

        updateData.setId(postId);
        updateData.setUserId(userId);
        updateData.setUpdateTime(LocalDateTime.now());
        return postMapper.updateById(updateData) > 0;
    }

    /**
     * 删除帖子（软删除）
     */
    public boolean deletePost(Long postId, Long userId) {
        CirclePost existing = postMapper.selectById(postId);
        if (existing == null || !existing.getUserId().equals(userId)) {
            return false;
        }

        existing.setStatus(CirclePost.STATUS_DELETED);
        existing.setUpdateTime(LocalDateTime.now());
        return postMapper.updateById(existing) > 0;
    }

    /**
     * 标记为已解决（失物招领）
     */
    public boolean markResolved(Long postId, Long userId) {
        CirclePost existing = postMapper.selectById(postId);
        if (existing == null || !existing.getUserId().equals(userId)) {
            return false;
        }

        existing.setStatus(CirclePost.STATUS_RESOLVED);
        existing.setUpdateTime(LocalDateTime.now());
        return postMapper.updateById(existing) > 0;
    }

    /**
     * 点赞/取消点赞
     */
    @Transactional
    public Map<String, Object> toggleLike(Long postId, Long userId) {
        int liked = likeMapper.checkLiked(postId, userId);

        if (liked > 0) {
            // 取消点赞
            QueryWrapper<CircleLike> wrapper = new QueryWrapper<>();
            wrapper.eq("post_id", postId).eq("user_id", userId);
            likeMapper.delete(wrapper);
            postMapper.decrementLikeCount(postId);
            return Map.of("liked", false, "message", "已取消点赞");
        } else {
            // 点赞
            CircleLike like = new CircleLike();
            like.setPostId(postId);
            like.setUserId(userId);
            like.setCreateTime(LocalDateTime.now());
            likeMapper.insert(like);
            postMapper.incrementLikeCount(postId);
            return Map.of("liked", true, "message", "点赞成功");
        }
    }

    /**
     * 获取评论列表
     */
    public List<CircleComment> getComments(Long postId) {
        QueryWrapper<CircleComment> wrapper = new QueryWrapper<>();
        wrapper.eq("post_id", postId);
        wrapper.orderByAsc("create_time");

        List<CircleComment> comments = commentMapper.selectList(wrapper);

        // 填充用户信息
        for (CircleComment comment : comments) {
            fillCommentAuthorInfo(comment);
        }

        return comments;
    }

    /**
     * 添加评论
     */
    @Transactional
    public CircleComment addComment(Long postId, Long userId, String content, Long parentId, Long replyToUserId) {
        CircleComment comment = new CircleComment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setParentId(parentId);
        comment.setReplyToUserId(replyToUserId);
        comment.setCreateTime(LocalDateTime.now());

        commentMapper.insert(comment);
        postMapper.incrementCommentCount(postId);

        // 填充用户信息
        fillCommentAuthorInfo(comment);

        return comment;
    }

    /**
     * 获取用户发布的帖子
     */
    public List<CirclePost> getUserPosts(Long userId) {
        QueryWrapper<CirclePost> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.ne("status", CirclePost.STATUS_DELETED);
        wrapper.orderByDesc("create_time");
        return postMapper.selectList(wrapper);
    }

    /**
     * 填充作者信息
     */
    private void fillAuthorInfo(CirclePost post) {
        try {
            Map<String, Object> userInfo = userFeignClient.getUserDetail(post.getUserId());
            if (userInfo != null && Boolean.TRUE.equals(userInfo.get("success"))) {
                post.setAuthorName((String) userInfo.get("nickname"));
                post.setAuthorAvatar((String) userInfo.get("avatar"));
            }
        } catch (Exception e) {
            post.setAuthorName("用户" + post.getUserId());
            post.setAuthorAvatar(null);
        }
    }

    /**
     * 填充评论作者信息
     */
    private void fillCommentAuthorInfo(CircleComment comment) {
        try {
            Map<String, Object> userInfo = userFeignClient.getUserDetail(comment.getUserId());
            if (userInfo != null && Boolean.TRUE.equals(userInfo.get("success"))) {
                comment.setAuthorName((String) userInfo.get("nickname"));
                comment.setAuthorAvatar((String) userInfo.get("avatar"));
            }

            if (comment.getReplyToUserId() != null) {
                Map<String, Object> replyUserInfo = userFeignClient.getUserDetail(comment.getReplyToUserId());
                if (replyUserInfo != null && Boolean.TRUE.equals(replyUserInfo.get("success"))) {
                    comment.setReplyToUserName((String) replyUserInfo.get("nickname"));
                }
            }
        } catch (Exception e) {
            comment.setAuthorName("用户" + comment.getUserId());
        }
    }

    /**
     * 获取帖子统计
     */
    public List<Map<String, Object>> getPostStats() {
        return postMapper.getPostStats();
    }
}
