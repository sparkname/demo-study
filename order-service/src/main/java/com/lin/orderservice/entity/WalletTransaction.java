package com.lin.orderservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 钱包交易记录实体
 */
@TableName("wallet_transaction")
public class WalletTransaction {
    @TableId(type = IdType.AUTO)
    private Long id;
    
    @TableField("user_id")
    private Long userId;           // 用户ID
    
    private BigDecimal amount;     // 交易金额
    private String type;           // 交易类型
    
    @TableField("task_id")
    private Long taskId;           // 关联任务ID
    
    @TableField("balance_before")
    private BigDecimal balanceBefore;  // 交易前余额
    
    @TableField("balance_after")
    private BigDecimal balanceAfter;   // 交易后余额
    
    private String description;    // 交易描述
    private Integer status;        // 状态: 0-失败, 1-成功, 2-处理中
    
    @TableField("create_time")
    private LocalDateTime createTime;

    // ============ 交易类型常量 ============
    public static final String TYPE_RECHARGE = "RECHARGE";   // 充值
    public static final String TYPE_WITHDRAW = "WITHDRAW";   // 提现
    public static final String TYPE_DEPOSIT = "DEPOSIT";     // 托管冻结
    public static final String TYPE_RELEASE = "RELEASE";     // 托管释放
    public static final String TYPE_EARN = "EARN";           // 赚取入账
    public static final String TYPE_REFUND = "REFUND";       // 退款

    // ============ Getters & Setters ============
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public Long getTaskId() { return taskId; }
    public void setTaskId(Long taskId) { this.taskId = taskId; }

    public BigDecimal getBalanceBefore() { return balanceBefore; }
    public void setBalanceBefore(BigDecimal balanceBefore) { this.balanceBefore = balanceBefore; }

    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public void setBalanceAfter(BigDecimal balanceAfter) { this.balanceAfter = balanceAfter; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }
}
