package com.lin.userservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 邀请奖励记录实体
 */
@TableName("invite_reward")
public class InviteReward {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("inviter_id")
    private Long inviterId; // 邀请人ID

    @TableField("invitee_id")
    private Long inviteeId; // 被邀请人ID

    @TableField("reward_amount")
    private BigDecimal rewardAmount; // 奖励金额

    private Integer status; // 状态: 0-待发放, 1-已发放, 2-已失效

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("issue_time")
    private LocalDateTime issueTime; // 发放时间

    // 状态常量
    public static final int STATUS_PENDING = 0;
    public static final int STATUS_ISSUED = 1;
    public static final int STATUS_EXPIRED = 2;

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getInviterId() {
        return inviterId;
    }

    public void setInviterId(Long inviterId) {
        this.inviterId = inviterId;
    }

    public Long getInviteeId() {
        return inviteeId;
    }

    public void setInviteeId(Long inviteeId) {
        this.inviteeId = inviteeId;
    }

    public BigDecimal getRewardAmount() {
        return rewardAmount;
    }

    public void setRewardAmount(BigDecimal rewardAmount) {
        this.rewardAmount = rewardAmount;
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

    public LocalDateTime getIssueTime() {
        return issueTime;
    }

    public void setIssueTime(LocalDateTime issueTime) {
        this.issueTime = issueTime;
    }
}
