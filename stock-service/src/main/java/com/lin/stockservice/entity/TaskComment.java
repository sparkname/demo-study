package com.lin.stockservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 任务评论实体（支持多层嵌套回复）
 */
@TableName("task_comment")
public class TaskComment {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("task_id")
    private Long taskId; // 任务ID

    @TableField("user_id")
    private Long userId; // 评论者ID

    private String content; // 评论内容

    @TableField("parent_id")
    private Long parentId; // 父评论ID(用于多层嵌套回复)

    @TableField("root_id")
    private Long rootId; // 根评论ID(便于查询整棵评论树)

    private Integer depth; // 嵌套深度(0=顶级评论)

    @TableField("reply_to_user_id")
    private Long replyToUserId; // 回复目标用户ID

    @TableField("like_count")
    private Integer likeCount; // 点赞数

    private Integer status; // 状态: 0-已删除, 1-正常

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    // ========== 非数据库字段，用于前端展示 ==========
    @TableField(exist = false)
    private String username; // 评论者用户名

    @TableField(exist = false)
    private String nickname; // 评论者昵称

    @TableField(exist = false)
    private String avatar; // 评论者头像

    @TableField(exist = false)
    private String replyToNickname; // 回复目标用户昵称

    @TableField(exist = false)
    private List<TaskComment> children; // 子评论列表

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public Long getRootId() {
        return rootId;
    }

    public void setRootId(Long rootId) {
        this.rootId = rootId;
    }

    public Integer getDepth() {
        return depth;
    }

    public void setDepth(Integer depth) {
        this.depth = depth;
    }

    public Long getReplyToUserId() {
        return replyToUserId;
    }

    public void setReplyToUserId(Long replyToUserId) {
        this.replyToUserId = replyToUserId;
    }

    public Integer getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(Integer likeCount) {
        this.likeCount = likeCount;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public String getReplyToNickname() {
        return replyToNickname;
    }

    public void setReplyToNickname(String replyToNickname) {
        this.replyToNickname = replyToNickname;
    }

    public List<TaskComment> getChildren() {
        return children;
    }

    public void setChildren(List<TaskComment> children) {
        this.children = children;
    }
}
