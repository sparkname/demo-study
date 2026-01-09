package com.lin.stockservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;

import java.time.LocalDateTime;

/**
 * 任务状态变更日志
 * 用于记录任务状态的每次变更，便于追踪和审计
 */
@TableName("task_status_log")
public class TaskStatusLog {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    @TableField("task_id")
    private Long taskId;           // 任务ID
    
    @TableField("from_status")
    private Integer fromStatus;    // 原状态
    
    @TableField("to_status")
    private Integer toStatus;      // 新状态
    
    @TableField("operator_id")
    private Long operatorId;       // 操作人ID
    
    @TableField("operator_type")
    private String operatorType;   // 操作人类型：PUBLISHER-发布者，HUNTER-猎人，SYSTEM-系统
    
    private String remark;         // 备注
    
    @TableField("create_time")
    private LocalDateTime createTime;

    // 操作人类型常量
    public static final String TYPE_PUBLISHER = "PUBLISHER";
    public static final String TYPE_HUNTER = "HUNTER";
    public static final String TYPE_SYSTEM = "SYSTEM";

    // ============ Getters & Setters ============
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public Integer getFromStatus() { return fromStatus; }
    public void setFromStatus(Integer fromStatus) { this.fromStatus = fromStatus; }

    public Integer getToStatus() { return toStatus; }
    public void setToStatus(Integer toStatus) { this.toStatus = toStatus; }

    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(Long operatorId) { this.operatorId = operatorId; }

    public String getOperatorType() { return operatorType; }
    public void setOperatorType(String operatorType) { this.operatorType = operatorType; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
