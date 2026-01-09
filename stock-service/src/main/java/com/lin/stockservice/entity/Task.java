package com.lin.stockservice.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Uni-Bounty 任务实体
 */
@TableName("task")
public class Task {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("publisher_id")
    private Long publisherId; // 发布者ID

    @TableField("hunter_id")
    private Long hunterId; // 接单者ID（猎人）

    private String title; // 任务标题
    private String description; // 任务描述
    private String category; // 分类
    private BigDecimal bounty; // 赏金
    private Integer status; // 状态: 0-待抢, 1-进行中, 2-待验收, 3-已完成, 4-已取消
    private LocalDateTime deadline; // 截止时间
    private String location; // 任务地点

    @TableField("image_url")
    private String imageUrl; // 任务附图URL

    @TableField("contact_info")
    private String contactInfo; // 联系方式

    private String remark; // 备注

    // ============ LBS 地理位置字段 ============
    private BigDecimal latitude; // 纬度
    private BigDecimal longitude; // 经度

    @TableField("geo_hash")
    private String geoHash; // GeoHash编码(用于快速检索)

    @TableField("grab_time")
    private LocalDateTime grabTime; // 抢单时间

    @TableField("complete_time")
    private LocalDateTime completeTime; // 完成时间

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    // ============ 非持久化字段 ============
    @TableField(exist = false)
    private Double distance; // 距离(米)，用于查询结果展示

    // ============ 任务状态常量 ============
    public static final int STATUS_WAITING = 0; // 待抢
    public static final int STATUS_IN_PROGRESS = 1; // 进行中
    public static final int STATUS_PENDING = 2; // 待验收
    public static final int STATUS_COMPLETED = 3; // 已完成
    public static final int STATUS_CANCELLED = 4; // 已取消

    // ============ Getters & Setters ============
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPublisherId() {
        return publisherId;
    }

    public void setPublisherId(Long publisherId) {
        this.publisherId = publisherId;
    }

    public Long getHunterId() {
        return hunterId;
    }

    public void setHunterId(Long hunterId) {
        this.hunterId = hunterId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getBounty() {
        return bounty;
    }

    public void setBounty(BigDecimal bounty) {
        this.bounty = bounty;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDateTime deadline) {
        this.deadline = deadline;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getContactInfo() {
        return contactInfo;
    }

    public void setContactInfo(String contactInfo) {
        this.contactInfo = contactInfo;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getGrabTime() {
        return grabTime;
    }

    public void setGrabTime(LocalDateTime grabTime) {
        this.grabTime = grabTime;
    }

    public LocalDateTime getCompleteTime() {
        return completeTime;
    }

    public void setCompleteTime(LocalDateTime completeTime) {
        this.completeTime = completeTime;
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

    // ============ LBS Getters & Setters ============
    public BigDecimal getLatitude() {
        return latitude;
    }

    public void setLatitude(BigDecimal latitude) {
        this.latitude = latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public void setLongitude(BigDecimal longitude) {
        this.longitude = longitude;
    }

    public String getGeoHash() {
        return geoHash;
    }

    public void setGeoHash(String geoHash) {
        this.geoHash = geoHash;
    }

    public Double getDistance() {
        return distance;
    }

    public void setDistance(Double distance) {
        this.distance = distance;
    }
}
