package com.lin.stockservice.scheduler;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.mapper.TaskMapper;
import com.lin.stockservice.service.TaskService;
import com.lin.stockservice.feign.UserFeignClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 任务过期调度器
 * 定时扫描并处理过期任务
 */
@Component
public class TaskExpiryScheduler {

    @Autowired
    private TaskMapper taskMapper;

    @Autowired
    private TaskService taskService;

    @Autowired
    private UserFeignClient userFeignClient;

    // 任务状态常量
    private static final int STATUS_PENDING = 0; // 待抢
    private static final int STATUS_IN_PROGRESS = 1; // 进行中
    private static final int STATUS_CLOSED = -1; // 已关闭

    /**
     * 每5分钟扫描过期任务
     */
    @Scheduled(fixedRate = 5 * 60 * 1000)
    @Transactional
    public void scanExpiredTasks() {
        LocalDateTime now = LocalDateTime.now();
        System.out.println("⏰ [任务过期检查] 开始扫描过期任务... 当前时间: " + now);

        // 1. 查找过期的待抢任务
        QueryWrapper<Task> pendingWrapper = new QueryWrapper<>();
        pendingWrapper.eq("status", STATUS_PENDING)
                .lt("deadline", now);

        List<Task> expiredPendingTasks = taskMapper.selectList(pendingWrapper);

        for (Task task : expiredPendingTasks) {
            handleExpiredPendingTask(task);
        }

        // 2. 查找过期的进行中任务（超过截止时间仍未完成）
        QueryWrapper<Task> progressWrapper = new QueryWrapper<>();
        progressWrapper.eq("status", STATUS_IN_PROGRESS)
                .lt("deadline", now);

        List<Task> expiredProgressTasks = taskMapper.selectList(progressWrapper);

        for (Task task : expiredProgressTasks) {
            handleExpiredProgressTask(task);
        }

        if (expiredPendingTasks.isEmpty() && expiredProgressTasks.isEmpty()) {
            System.out.println("✅ [任务过期检查] 无过期任务");
        } else {
            System.out.println("📊 [任务过期检查] 处理完成: " +
                    expiredPendingTasks.size() + " 个待抢任务过期, " +
                    expiredProgressTasks.size() + " 个进行中任务过期");
        }
    }

    /**
     * 处理过期的待抢任务
     * - 状态改为已关闭
     * - 解冻发布者的托管资金
     */
    private void handleExpiredPendingTask(Task task) {
        try {
            System.out.println("⏰ 处理过期待抢任务: ID=" + task.getId() + ", 标题=" + task.getTitle());

            // 更新任务状态为关闭
            task.setStatus(STATUS_CLOSED);
            taskMapper.updateById(task);

            // 解冻发布者资金
            try {
                taskService.unfreezePublisherFunds(task.getPublisherId(), task.getBounty(), task.getId());
                System.out.println("💰 已解冻发布者 " + task.getPublisherId() + " 的托管资金: ¥" + task.getBounty());
            } catch (Exception e) {
                System.err.println("⚠️ 解冻资金失败: " + e.getMessage());
            }

        } catch (Exception e) {
            System.err.println("❌ 处理过期任务失败: ID=" + task.getId() + ", 错误: " + e.getMessage());
        }
    }

    /**
     * 处理过期的进行中任务
     * - 状态改为已关闭
     * - 解冻发布者的托管资金
     * - 扣除猎人信用分
     */
    private void handleExpiredProgressTask(Task task) {
        try {
            System.out.println("⏰ 处理超时进行中任务: ID=" + task.getId() + ", 标题=" + task.getTitle());

            // 更新任务状态为关闭
            task.setStatus(STATUS_CLOSED);
            taskMapper.updateById(task);

            // 解冻发布者资金
            try {
                taskService.unfreezePublisherFunds(task.getPublisherId(), task.getBounty(), task.getId());
                System.out.println("💰 已解冻发布者 " + task.getPublisherId() + " 的托管资金: ¥" + task.getBounty());
            } catch (Exception e) {
                System.err.println("⚠️ 解冻资金失败: " + e.getMessage());
            }

            // 扣除猎人信用分 (任务超时扣10分)
            if (task.getHunterId() != null) {
                System.out.println("📉 猎人 " + task.getHunterId() + " 任务超时，需扣除信用分");
                try {
                    userFeignClient.updateCredit(task.getHunterId(), -10, "任务超时未完成");
                    System.out.println("✅ 已扣除猎人 " + task.getHunterId() + " 信用分: -10");
                } catch (Exception e) {
                    System.err.println("⚠️ 扣除信用分失败: " + e.getMessage());
                }
            }

        } catch (Exception e) {
            System.err.println("❌ 处理超时任务失败: ID=" + task.getId() + ", 错误: " + e.getMessage());
        }
    }

    /**
     * 每天凌晨2点清理超过30天的已关闭任务（可选）
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void cleanupOldClosedTasks() {
        System.out.println("🧹 [任务清理] 开始清理超过30天的已关闭任务...");

        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);

        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.eq("status", STATUS_CLOSED)
                .lt("update_time", thirtyDaysAgo);

        // 这里可以选择删除或归档
        // 暂时只做统计
        Long count = taskMapper.selectCount(wrapper);
        System.out.println("📊 [任务清理] 发现 " + count + " 个超过30天的已关闭任务");
    }
}
