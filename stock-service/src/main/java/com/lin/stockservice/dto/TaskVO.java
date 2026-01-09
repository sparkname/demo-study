package com.lin.stockservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 任务视图对象
 */
public class TaskVO {
    private Long id;
    private Long orderId;           // 订单ID（等于任务ID，前端兼容字段）
    private Long publisherId;
    private String publisherName;   // 发布者昵称
    private String publisherAvatar; // 发布者头像
    private Integer publisherReputationScore; // 发布者信誉分
    private Integer publisherPublishCount;    // 发布者发布任务数
    private Integer publisherCompleteCount;   // 发布者完成任务数
    private Double publisherCompleteRate;     // 发布者完成率
    private PublisherInfo publisher;          // 嵌套的发布者信息对象（供前端使用）
    private Long hunterId;
    private String hunterName;      // 接单者昵称
    private String hunterAvatar;    // 接单者头像
    private HunterInfo hunter;                // 嵌套的接单者信息对象（供前端使用）
    private CounterpartInfo counterpart;      // 对方信息（订单页面使用）
    private String title;
    private String description;
    private String category;
    private BigDecimal bounty;
    private Integer status;
    private String statusText;      // 状态文本
    private String statusCode;      // 状态码字符串（前端期望格式：IN_PROGRESS, COMPLETED 等）
    private LocalDateTime deadline;
    private String location;
    private String imageUrl;
    private String contactInfo;
    private String remark;
    private LocalDateTime grabTime;
    private LocalDateTime completeTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;   // 更新时间（前端兼容字段）
    private Integer viewCount;      // 浏览量

    /**
     * 发布者信息内部类（前端期望的嵌套格式）
     */
    public static class PublisherInfo {
        private Long id;
        private String nickname;
        private String avatar;
        private Integer creditScore;
        private Integer publishCount;
        private Integer completeCount;
        private Double completeRate;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }
        public String getAvatar() { return avatar; }
        public void setAvatar(String avatar) { this.avatar = avatar; }
        public Integer getCreditScore() { return creditScore; }
        public void setCreditScore(Integer creditScore) { this.creditScore = creditScore; }
        public Integer getPublishCount() { return publishCount; }
        public void setPublishCount(Integer publishCount) { this.publishCount = publishCount; }
        public Integer getCompleteCount() { return completeCount; }
        public void setCompleteCount(Integer completeCount) { this.completeCount = completeCount; }
        public Double getCompleteRate() { return completeRate; }
        public void setCompleteRate(Double completeRate) { this.completeRate = completeRate; }
    }

    /**
     * 接单者信息内部类
     */
    public static class HunterInfo {
        private Long id;
        private String nickname;
        private String avatar;
        private Integer creditScore;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }
        public String getAvatar() { return avatar; }
        public void setAvatar(String avatar) { this.avatar = avatar; }
        public Integer getCreditScore() { return creditScore; }
        public void setCreditScore(Integer creditScore) { this.creditScore = creditScore; }
    }

    /**
     * 对方信息内部类（订单页面使用，根据查看者角色显示发布者或接单者）
     */
    public static class CounterpartInfo {
        private Long id;
        private String nickname;
        private String avatar;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getNickname() { return nickname; }
        public void setNickname(String nickname) { this.nickname = nickname; }
        public String getAvatar() { return avatar; }
        public void setAvatar(String avatar) { this.avatar = avatar; }
    }

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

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

    public String getStatusCode() { return statusCode; }
    public void setStatusCode(String statusCode) { this.statusCode = statusCode; }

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

    public LocalDateTime getUpdateTime() { return updateTime; }
    public void setUpdateTime(LocalDateTime updateTime) { this.updateTime = updateTime; }

    // 新增字段的 Getters & Setters
    public String getPublisherAvatar() { return publisherAvatar; }
    public void setPublisherAvatar(String publisherAvatar) { this.publisherAvatar = publisherAvatar; }

    public Integer getPublisherReputationScore() { return publisherReputationScore; }
    public void setPublisherReputationScore(Integer publisherReputationScore) { this.publisherReputationScore = publisherReputationScore; }

    public Integer getPublisherPublishCount() { return publisherPublishCount; }
    public void setPublisherPublishCount(Integer publisherPublishCount) { this.publisherPublishCount = publisherPublishCount; }

    public Integer getPublisherCompleteCount() { return publisherCompleteCount; }
    public void setPublisherCompleteCount(Integer publisherCompleteCount) { this.publisherCompleteCount = publisherCompleteCount; }

    public Double getPublisherCompleteRate() { return publisherCompleteRate; }
    public void setPublisherCompleteRate(Double publisherCompleteRate) { this.publisherCompleteRate = publisherCompleteRate; }

    public String getHunterAvatar() { return hunterAvatar; }
    public void setHunterAvatar(String hunterAvatar) { this.hunterAvatar = hunterAvatar; }

    public Integer getViewCount() { return viewCount; }
    public void setViewCount(Integer viewCount) { this.viewCount = viewCount; }

    // 嵌套对象的 Getters & Setters
    public PublisherInfo getPublisher() { return publisher; }
    public void setPublisher(PublisherInfo publisher) { this.publisher = publisher; }

    public HunterInfo getHunter() { return hunter; }
    public void setHunter(HunterInfo hunter) { this.hunter = hunter; }

    public CounterpartInfo getCounterpart() { return counterpart; }
    public void setCounterpart(CounterpartInfo counterpart) { this.counterpart = counterpart; }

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

    /**
     * 获取状态码字符串（前端期望格式）
     */
    public static String getStatusCode(Integer status) {
        if (status == null) return "UNKNOWN";
        switch (status) {
            case 0: return "WAITING";
            case 1: return "IN_PROGRESS";
            case 2: return "PENDING_REVIEW";
            case 3: return "COMPLETED";
            case 4: return "CANCELLED";
            default: return "UNKNOWN";
        }
    }
}
