package com.lin.stockservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 用户任务行为实体
 * 用于推荐系统记录用户与任务的交互行为
 */
@TableName("user_task_behavior")
public class UserTaskBehavior {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("task_id")
    private Long taskId;

    @TableField("behavior_type")
    private String behaviorType; // VIEW, CLICK, FAVORITE, GRAB, COMPLETE

    private String category; // 任务分类（冗余存储）

    @TableField("create_time")
    private LocalDateTime createTime;

    // 行为类型常量
    public static final String BEHAVIOR_VIEW = "VIEW";
    public static final String BEHAVIOR_CLICK = "CLICK";
    public static final String BEHAVIOR_FAVORITE = "FAVORITE";
    public static final String BEHAVIOR_GRAB = "GRAB";
    public static final String BEHAVIOR_COMPLETE = "COMPLETE";

    // ============ Getters & Setters ============
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getBehaviorType() {
        return behaviorType;
    }

    public void setBehaviorType(String behaviorType) {
        this.behaviorType = behaviorType;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
