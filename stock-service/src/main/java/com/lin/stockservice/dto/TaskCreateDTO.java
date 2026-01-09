package com.lin.stockservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 创建任务请求 DTO
 */
public class TaskCreateDTO {
    private String title;          // 任务标题
    private String description;    // 任务描述
    private String category;       // 分类
    private BigDecimal bounty;     // 赏金
    private LocalDateTime deadline; // 截止时间
    private String expireTime;     // 过期时间（ISO格式字符串）
    private String location;       // 任务地点
    private String contactInfo;    // 联系方式
    private String remark;         // 备注
    private Map<String, Object> startPoint;  // 起点信息
    private Map<String, Object> endPoint;    // 终点信息
    private List<String> tags;     // 标签列表
    private List<String> images;   // 图片URL列表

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

    public String getExpireTime() { return expireTime; }
    public void setExpireTime(String expireTime) { this.expireTime = expireTime; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public String getContactInfo() { return contactInfo; }
    public void setContactInfo(String contactInfo) { this.contactInfo = contactInfo; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public Map<String, Object> getStartPoint() { return startPoint; }
    public void setStartPoint(Map<String, Object> startPoint) { this.startPoint = startPoint; }

    public Map<String, Object> getEndPoint() { return endPoint; }
    public void setEndPoint(Map<String, Object> endPoint) { this.endPoint = endPoint; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags; }

    public List<String> getImages() { return images; }
    public void setImages(List<String> images) { this.images = images; }
}
