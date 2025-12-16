package com.lin.stockservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 任务视图对象
 */
public class TaskVO {
    private Long id;
    private Long publisherId;
    private String publisherName;   // 发布者昵称
    private Long hunterId;
    private String hunterName;      // 接单者昵称
    private String title;
    private String description;
    private String category;
    private BigDecimal bounty;
    private Integer status;
    private String statusText;      // 状态文本
    private LocalDateTime deadline;
    private String location;
    private String imageUrl;
    private String contactInfo;
    private String remark;
    private LocalDateTime grabTime;
    private LocalDateTime completeTime;
    private LocalDateTime createTime;

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getPublisherId() { return publisherId; }
    public void setPublisherId(Long publisherId) { this.publisherId = publisherId; }

    public String getPublisherName() { return publisherName; }
    public void setPublisherName(String publisherName) { this.publisherName = publisherName; }

    public Long getHunterId() { return hunterId; }
    public void setHunterId(Long hunterId) { this.hunterId = hunterId; }

    public String getHunterName() { return hunterName; }
    public void setHunterName(String hunterName) { this.hunterName = hunterName; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public BigDecimal getBounty() { return bounty; }
    public void setBounty(BigDecimal bounty) { this.bounty = bounty; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public String getStatusText() { return statusText; }
    public void setStatusText(String statusText) { this.statusText = statusText; }

    public LocalDateTime getDeadline() { return deadline; }
    public void setDeadline(LocalDateTime deadline) { this.deadline = deadline; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getContactInfo() { return contactInfo; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public LocalDateTime getGrabTime() { return grabTime; }
    public void setGrabTime(LocalDateTime grabTime) { this.grabTime = grabTime; }

    public LocalDateTime getCompleteTime() { return completeTime; }
    public void setCompleteTime(LocalDateTime completeTime) { this.completeTime = completeTime; }

    public LocalDateTime getCreateTime() { return createTime; }
    public void setCreateTime(LocalDateTime createTime) { this.createTime = createTime; }

    // 状态转换
    public static String getStatusText(Integer status) {
        if (status == null) return "未知";
        switch (status) {
            case 0: return "待抢单";
            case 1: return "进行中";
            case 2: return "待验收";
            case 3: return "已完成";
            case 4: return "已取消";
            default: return "未知";
        }
    }
}
