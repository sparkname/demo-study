package com.lin.stockservice.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.stockservice.entity.TaskComment;
import com.lin.stockservice.mapper.TaskCommentMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 任务评论服务（支持多层嵌套回复）
 */
@Service
public class CommentService extends ServiceImpl<TaskCommentMapper, TaskComment> {

    @Autowired
    private TaskCommentMapper commentMapper;

    /**
     * 获取任务的评论列表（树形结构）
     * 返回顶级评论，每个顶级评论包含其所有子评论（嵌套）
     */
    public Map<String, Object> getCommentsByTaskId(Long taskId, int page, int size) {
        Map<String, Object> result = new HashMap<>();

        // 获取根评论（分页）
        int offset = (page - 1) * size;
        List<TaskComment> rootComments = commentMapper.selectRootComments(taskId, offset, size);

        // 获取根评论总数
        int total = commentMapper.countRootComments(taskId);

        // 为每个根评论加载子评论
        for (TaskComment root : rootComments) {
            List<TaskComment> children = commentMapper.selectChildrenByRootId(root.getId());
            // 构建嵌套树结构
            root.setChildren(buildCommentTree(children, root.getId()));
        }

        result.put("comments", rootComments);
        result.put("total", total);
        result.put("page", page);
        result.put("size", size);
        result.put("totalPages", (int) Math.ceil((double) total / size));

        return result;
    }

    /**
     * 构建评论树（递归嵌套）
     */
    private List<TaskComment> buildCommentTree(List<TaskComment> allChildren, Long parentId) {
        List<TaskComment> result = new ArrayList<>();

        for (TaskComment comment : allChildren) {
            if (parentId.equals(comment.getParentId())) {
                // 递归获取子评论
                List<TaskComment> subChildren = buildCommentTree(allChildren, comment.getId());
                comment.setChildren(subChildren.isEmpty() ? null : subChildren);
                result.add(comment);
            }
        }

        return result;
    }

    /**
     * 获取评论列表（扁平结构，按时间排序）
     * 适合移动端展示
     */
    public Map<String, Object> getCommentsFlatList(Long taskId, int page, int size) {
        Map<String, Object> result = new HashMap<>();

        // 获取所有评论（带用户信息）
        List<TaskComment> allComments = commentMapper.selectCommentsWithUserInfo(taskId);

        // 分页
        int total = allComments.size();
        int start = (page - 1) * size;
        int end = Math.min(start + size, total);

        List<TaskComment> pagedComments = start < total ? allComments.subList(start, end) : new ArrayList<>();

        result.put("comments", pagedComments);
        result.put("total", total);
        result.put("page", page);
        result.put("size", size);

        return result;
    }

    /**
     * 添加评论
     * 
     * @param taskId   任务ID
     * @param userId   用户ID
     * @param content  评论内容
     * @param parentId 父评论ID（回复时填写）
     */
    @Transactional
    public TaskComment addComment(Long taskId, Long userId, String content, Long parentId) {
        TaskComment comment = new TaskComment();
        comment.setTaskId(taskId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setLikeCount(0);
        comment.setStatus(1);

        if (parentId != null) {
            // 这是一条回复
            TaskComment parentComment = commentMapper.selectById(parentId);
            if (parentComment != null) {
                comment.setParentId(parentId);
                comment.setReplyToUserId(parentComment.getUserId());

                // 设置 rootId 和 depth
                if (parentComment.getRootId() != null) {
                    // 父评论是子评论，继承根ID
                    comment.setRootId(parentComment.getRootId());
                    comment.setDepth(parentComment.getDepth() + 1);
                } else {
                    // 父评论是根评论
                    comment.setRootId(parentComment.getId());
                    comment.setDepth(1);
                }
            }
        } else {
            // 顶级评论
            comment.setDepth(0);
        }

        commentMapper.insert(comment);

        // 如果是根评论，更新自己的 rootId（可选，保持一致性）
        // 实际上顶级评论的 rootId 为 null 即可

        System.out.println("💬 评论添加成功: taskId=" + taskId + ", userId=" + userId +
                ", parentId=" + parentId + ", depth=" + comment.getDepth());

        return comment;
    }

    /**
     * 删除评论（软删除）
     */
    @Transactional
    public boolean deleteComment(Long commentId, Long userId) {
        TaskComment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            return false;
        }

        // 只有评论者本人可以删除
        if (!userId.equals(comment.getUserId())) {
            return false;
        }

        comment.setStatus(0); // 软删除
        commentMapper.updateById(comment);

        return true;
    }

    /**
     * 点赞评论
     */
    @Transactional
    public boolean likeComment(Long commentId) {
        TaskComment comment = commentMapper.selectById(commentId);
        if (comment == null || comment.getStatus() == 0) {
            return false;
        }

        comment.setLikeCount(comment.getLikeCount() + 1);
        commentMapper.updateById(comment);

        return true;
    }

    /**
     * 获取任务的评论总数
     */
    public int getCommentCount(Long taskId) {
        return commentMapper.countByTaskId(taskId);
    }
}
