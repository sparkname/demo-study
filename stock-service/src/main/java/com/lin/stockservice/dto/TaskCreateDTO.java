package com.lin.stockservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 创建任务请求 DTO
 */
public class TaskCreateDTO {
    private String title;          // 任务标题
    private String description;    // 任务描述
    private String category;       // 分类
    private BigDecimal bounty;     // 赏金
    private LocalDateTime deadline; // 截止时间
    private String location;       // 任务地点
    private String contactInfo;    // 联系方式
    private String remark;         // 备注

    // Getters & Setters
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public BigDecimal getBounty() { return bounty; }
    public void setBounty(BigDecimal bounty) { this.bounty = bounty; }

    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getContactInfo() { return contactInfo; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
