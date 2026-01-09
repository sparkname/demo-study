package com.lin.userservice.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lin.userservice.entity.InviteReward;
import com.lin.userservice.entity.User;
import com.lin.userservice.mapper.InviteRewardMapper;
import com.lin.userservice.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/**
 * 邀请奖励服务
 */
@Service
public class InviteService {

    @Autowired
    private InviteRewardMapper inviteRewardMapper;

    @Autowired
    private UserMapper userMapper;

    // 奖励金额
    private static final BigDecimal REWARD_AMOUNT = new BigDecimal("5.00");

    // 每人最多邀请人数
    private static final int MAX_INVITE_COUNT = 20;

    // 邀请码字符集
    private static final String INVITE_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    /**
     * 生成用户的邀请码
     */
    @Transactional
    public String generateInviteCode(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return null;
        }

        // 如果已有邀请码，直接返回
        if (user.getInviteCode() != null && !user.getInviteCode().isEmpty()) {
            return user.getInviteCode();
        }

        // 生成6位唯一邀请码
        String inviteCode = generateUniqueCode();
        user.setInviteCode(inviteCode);
        userMapper.updateById(user);

        System.out.println("🎉 用户 " + userId + " 生成邀请码: " + inviteCode);
        return inviteCode;
    }

    /**
     * 生成唯一邀请码
     */
    private String generateUniqueCode() {
        Random random = new Random();
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder code = new StringBuilder();
            for (int i = 0; i < 6; i++) {
                code.append(INVITE_CODE_CHARS.charAt(random.nextInt(INVITE_CODE_CHARS.length())));
            }
            String inviteCode = code.toString();

            // 检查唯一性
            QueryWrapper<User> wrapper = new QueryWrapper<>();
            wrapper.eq("invite_code", inviteCode);
            if (userMapper.selectCount(wrapper) == 0) {
                return inviteCode;
            }
        }
        // 备用方案：使用时间戳
        return "INV" + System.currentTimeMillis() % 1000000;
    }

    /**
     * 绑定邀请关系（新用户注册时）
     */
    @Transactional
    public boolean bindInviter(Long newUserId, String inviteCode) {
        if (inviteCode == null || inviteCode.isEmpty()) {
            return false;
        }

        // 查找邀请人
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("invite_code", inviteCode);
        User inviter = userMapper.selectOne(wrapper);

        if (inviter == null) {
            System.out.println("⚠️ 邀请码无效: " + inviteCode);
            return false;
        }

        // 检查邀请人是否达到上限
        if (inviter.getInviteCount() != null && inviter.getInviteCount() >= MAX_INVITE_COUNT) {
            System.out.println("⚠️ 邀请人 " + inviter.getId() + " 已达邀请上限");
            return false;
        }

        // 不能邀请自己
        if (inviter.getId().equals(newUserId)) {
            return false;
        }

        // 更新新用户的 invitedBy
        User newUser = userMapper.selectById(newUserId);
        if (newUser == null || newUser.getInvitedBy() != null) {
            return false; // 已被邀请过
        }

        newUser.setInvitedBy(inviter.getId());
        userMapper.updateById(newUser);

        // 更新邀请人的邀请计数
        inviter.setInviteCount((inviter.getInviteCount() == null ? 0 : inviter.getInviteCount()) + 1);
        userMapper.updateById(inviter);

        // 创建邀请奖励记录（待发放状态）
        InviteReward reward = new InviteReward();
        reward.setInviterId(inviter.getId());
        reward.setInviteeId(newUserId);
        reward.setRewardAmount(REWARD_AMOUNT);
        reward.setStatus(InviteReward.STATUS_PENDING);
        inviteRewardMapper.insert(reward);

        System.out.println("🤝 邀请关系绑定成功: " + inviter.getId() + " -> " + newUserId);
        return true;
    }

    /**
     * 发放邀请奖励（被邀请人完成首单时触发）
     */
    @Transactional
    public boolean issueReward(Long inviteeId) {
        // 查找待发放的奖励记录
        QueryWrapper<InviteReward> wrapper = new QueryWrapper<>();
        wrapper.eq("invitee_id", inviteeId);
        wrapper.eq("status", InviteReward.STATUS_PENDING);
        InviteReward reward = inviteRewardMapper.selectOne(wrapper);

        if (reward == null) {
            return false;
        }

        // 发放奖励给邀请人
        User inviter = userMapper.selectById(reward.getInviterId());
        if (inviter == null) {
            return false;
        }

        // 增加邀请人余额
        inviter.setBalance(inviter.getBalance().add(reward.getRewardAmount()));
        userMapper.updateById(inviter);

        // 更新奖励记录状态
        reward.setStatus(InviteReward.STATUS_ISSUED);
        reward.setIssueTime(LocalDateTime.now());
        inviteRewardMapper.updateById(reward);

        System.out.println("💰 邀请奖励发放成功: 邀请人 " + reward.getInviterId() +
                " 获得 ¥" + reward.getRewardAmount());
        return true;
    }

    /**
     * 获取邀请统计
     */
    public InviteStats getInviteStats(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return null;
        }

        InviteStats stats = new InviteStats();
        stats.setInviteCode(user.getInviteCode());
        stats.setTotalInvited(inviteRewardMapper.countByInviterId(userId));
        stats.setRewardIssued(inviteRewardMapper.countIssuedByInviterId(userId));
        stats.setRemainingSlots(MAX_INVITE_COUNT - stats.getTotalInvited());
        stats.setTotalReward(REWARD_AMOUNT.multiply(BigDecimal.valueOf(stats.getRewardIssued())));

        return stats;
    }

    /**
     * 获取邀请记录列表
     */
    public List<InviteReward> getInviteRecords(Long userId) {
        return inviteRewardMapper.selectByInviterId(userId);
    }

    /**
     * 邀请统计数据类
     */
    public static class InviteStats {
        private String inviteCode;
        private int totalInvited; // 已邀请人数
        private int rewardIssued; // 已发放奖励数
        private int remainingSlots; // 剩余邀请名额
        private BigDecimal totalReward; // 累计奖励金额

        // Getters and Setters
        public String getInviteCode() {
            return inviteCode;
        }

        public void setInviteCode(String inviteCode) {
            this.inviteCode = inviteCode;
        }

        public int getTotalInvited() {
            return totalInvited;
        }

        public void setTotalInvited(int totalInvited) {
            this.totalInvited = totalInvited;
        }

        public int getRewardIssued() {
            return rewardIssued;
        }

        public void setRewardIssued(int rewardIssued) {
            this.rewardIssued = rewardIssued;
        }

        public int getRemainingSlots() {
            return remainingSlots;
        }

        public void setRemainingSlots(int remainingSlots) {
            this.remainingSlots = remainingSlots;
        }

        public BigDecimal getTotalReward() {
            return totalReward;
        }

        public void setTotalReward(BigDecimal totalReward) {
            this.totalReward = totalReward;
        }
    }
}
