package com.lin.userservice.service;

import com.lin.userservice.entity.CreditLog;
import com.lin.userservice.entity.User;
import com.lin.userservice.mapper.CreditLogMapper;
import com.lin.userservice.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 信用分服务
 */
@Service
public class CreditService {

    @Autowired
    private CreditLogMapper creditLogMapper;

    @Autowired
    private UserMapper userMapper;

    // 信用分规则常量
    public static final int COMPLETE_TASK_HUNTER = 2; // 完成任务（猎人）
    public static final int CONFIRM_TASK_PUBLISHER = 1; // 任务验收通过（发布者）
    public static final int CANCEL_GRABBED_TASK = -5; // 取消已被抢的任务（发布者）
    public static final int ABANDON_TASK = -10; // 放弃任务（猎人）
    public static final int TASK_TIMEOUT = -5; // 超时未完成
    public static final int REPORT_VIOLATION = -20; // 被举报（处理为违规）
    public static final int FIVE_STAR_REVIEW = 1; // 收到5星好评

    // 最低/最高信用分
    public static final int MIN_SCORE = 0;
    public static final int MAX_SCORE = 100;

    /**
     * 更新信用分
     * 
     * @param userId      用户ID
     * @param delta       变化值（正/负）
     * @param reason      变化原因
     * @param relatedType 关联类型
     * @param relatedId   关联ID
     * @return 更新后的信用分
     */
    @Transactional
    public int updateCredit(Long userId, int delta, String reason, String relatedType, Long relatedId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        int scoreBefore = user.getReputationScore() != null ? user.getReputationScore() : 100;
        int scoreAfter = Math.max(MIN_SCORE, Math.min(MAX_SCORE, scoreBefore + delta));

        // 更新用户信用分
        user.setReputationScore(scoreAfter);
        userMapper.updateById(user);

        // 记录日志
        CreditLog log = new CreditLog();
        log.setUserId(userId);
        log.setDelta(delta);
        log.setScoreBefore(scoreBefore);
        log.setScoreAfter(scoreAfter);
        log.setReason(reason);
        log.setRelatedType(relatedType);
        log.setRelatedId(relatedId);
        creditLogMapper.insert(log);

        String emoji = delta > 0 ? "📈" : "📉";
        System.out.println(emoji + " 信用分变更: 用户 " + userId + " [" + scoreBefore + " -> " + scoreAfter + "] " + reason);

        return scoreAfter;
    }

    /**
     * 任务完成时更新信用分（猎人）
     */
    public void onTaskCompleted(Long hunterId, Long taskId) {
        updateCredit(hunterId, COMPLETE_TASK_HUNTER, "完成任务", "TASK", taskId);
    }

    /**
     * 任务验收通过时更新信用分（发布者）
     */
    public void onTaskConfirmed(Long publisherId, Long taskId) {
        updateCredit(publisherId, CONFIRM_TASK_PUBLISHER, "任务验收通过", "TASK", taskId);
    }

    /**
     * 取消已被抢的任务（发布者扣分）
     */
    public void onCancelGrabbedTask(Long publisherId, Long taskId) {
        updateCredit(publisherId, CANCEL_GRABBED_TASK, "取消已被抢的任务", "TASK", taskId);
    }

    /**
     * 放弃任务（猎人扣分）
     */
    public void onAbandonTask(Long hunterId, Long taskId) {
        updateCredit(hunterId, ABANDON_TASK, "放弃任务", "TASK", taskId);
    }

    /**
     * 任务超时未完成
     */
    public void onTaskTimeout(Long hunterId, Long taskId) {
        updateCredit(hunterId, TASK_TIMEOUT, "任务超时未完成", "TASK", taskId);
    }

    /**
     * 举报处理为违规
     */
    public void onReportViolation(Long violatorId, Long reportId) {
        updateCredit(violatorId, REPORT_VIOLATION, "被举报违规", "REPORT", reportId);
    }

    /**
     * 收到5星好评
     */
    public void onFiveStarReview(Long userId, Long reviewId) {
        updateCredit(userId, FIVE_STAR_REVIEW, "收到5星好评", "REVIEW", reviewId);
    }

    /**
     * 获取信用分变更记录
     */
    public List<CreditLog> getCreditHistory(Long userId, int limit) {
        return creditLogMapper.selectByUserId(userId, limit);
    }

    /**
     * 获取信用等级
     */
    public String getCreditLevel(int score) {
        if (score >= 90)
            return "优秀";
        if (score >= 70)
            return "良好";
        if (score >= 50)
            return "一般";
        return "较差";
    }

    /**
     * 获取用户信用信息
     */
    public CreditInfo getCreditInfo(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return null;
        }

        int score = user.getReputationScore() != null ? user.getReputationScore() : 100;
        CreditInfo info = new CreditInfo();
        info.setScore(score);
        info.setLevel(getCreditLevel(score));
        return info;
    }

    /**
     * 信用信息数据类
     */
    public static class CreditInfo {
        private int score;
        private String level;

        public int getScore() {
            return score;
        }

        public void setScore(int score) {
            this.score = score;
        }

        public String getLevel() {
            return level;
        }

        public void setLevel(String level) {
            this.level = level;
        }
    }
}
