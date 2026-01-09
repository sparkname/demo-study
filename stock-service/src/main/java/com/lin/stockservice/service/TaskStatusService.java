package com.lin.stockservice.service;

import com.lin.stockservice.entity.Task;
import com.lin.stockservice.entity.TaskStatusLog;
import com.lin.stockservice.mapper.TaskMapper;
import com.lin.stockservice.mapper.TaskStatusLogMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 任务状态管理服务
 * 
 * 提供带状态校验和日志记录的任务状态变更操作
 * 保证业务闭环的完整性
 */
@Service
public class TaskStatusService {

    @Autowired
    private TaskMapper taskMapper;

    @Autowired
    private TaskStatusLogMapper statusLogMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    // Redis 任务状态 Key 前缀
    private static final String TASK_STATUS_KEY = "task:status:";
    private static final String TASK_HUNTER_KEY = "task:hunter:";

    /**
     * 抢单成功后更新任务状态
     * 
     * @param taskId 任务ID
     * @param hunterId 猎人ID
     * @return 是否更新成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean grabTaskWithLog(Long taskId, Long hunterId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            return false;
        }
        
        // 状态校验
        if (task.getStatus() != Task.STATUS_WAITING) {
            return false;
        }
        
        Integer oldStatus = task.getStatus();
        
        // 更新任务
        task.setHunterId(hunterId);
        task.setStatus(Task.STATUS_IN_PROGRESS);
        task.setGrabTime(LocalDateTime.now());
        taskMapper.updateById(task);
        
        // 记录状态变更日志
        logStatusChange(taskId, oldStatus, Task.STATUS_IN_PROGRESS, 
                hunterId, TaskStatusLog.TYPE_HUNTER, "抢单成功");
        
        return true;
    }

    /**
     * 提交任务（猎人完成任务后提交）
     * 
     * @param taskId 任务ID
     * @param hunterId 猎人ID
     * @return 是否更新成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean submitTaskWithLog(Long taskId, Long hunterId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            return false;
        }
        
        // 验证是否为任务的猎人
        if (!hunterId.equals(task.getHunterId())) {
            return false;
        }
        
        // 状态校验：只有进行中的任务可以提交
        if (task.getStatus() != Task.STATUS_IN_PROGRESS) {
            return false;
        }
        
        Integer oldStatus = task.getStatus();
        
        // 更新任务状态
        task.setStatus(Task.STATUS_PENDING);
        taskMapper.updateById(task);
        
        // 更新 Redis 状态
        redisTemplate.opsForValue().set(TASK_STATUS_KEY + taskId, "2");
        
        // 记录状态变更日志
        logStatusChange(taskId, oldStatus, Task.STATUS_PENDING, 
                hunterId, TaskStatusLog.TYPE_HUNTER, "任务已提交，等待验收");
        
        return true;
    }

    /**
     * 确认验收（发布者验收通过）
     * 
     * @param taskId 任务ID
     * @param publisherId 发布者ID
     * @return 是否更新成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean confirmTaskWithLog(Long taskId, Long publisherId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            return false;
        }
        
        // 验证是否为任务的发布者
        if (!publisherId.equals(task.getPublisherId())) {
            return false;
        }
        
        // 状态校验：只有待验收的任务可以确认
        if (task.getStatus() != Task.STATUS_PENDING) {
            return false;
        }
        
        Integer oldStatus = task.getStatus();
        
        // 更新任务状态
        task.setStatus(Task.STATUS_COMPLETED);
        task.setCompleteTime(LocalDateTime.now());
        taskMapper.updateById(task);
        
        // 清理 Redis
        redisTemplate.delete(TASK_STATUS_KEY + taskId);
        redisTemplate.delete(TASK_HUNTER_KEY + taskId);
        
        // 记录状态变更日志
        logStatusChange(taskId, oldStatus, Task.STATUS_COMPLETED, 
                publisherId, TaskStatusLog.TYPE_PUBLISHER, "任务验收通过，已完成");
        
        return true;
    }

    /**
     * 取消任务
     * 
     * @param taskId 任务ID
     * @param publisherId 发布者ID
     * @return 是否更新成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelTaskWithLog(Long taskId, Long publisherId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            return false;
        }
        
        // 验证是否为任务的发布者
        if (!publisherId.equals(task.getPublisherId())) {
            return false;
        }
        
        // 状态校验：只有待抢单状态可以取消
        if (task.getStatus() != Task.STATUS_WAITING) {
            return false;
        }
        
        Integer oldStatus = task.getStatus();
        
        // 更新任务状态
        task.setStatus(Task.STATUS_CANCELLED);
        taskMapper.updateById(task);
        
        // 清理 Redis
        redisTemplate.delete(TASK_STATUS_KEY + taskId);
        
        // 记录状态变更日志
        logStatusChange(taskId, oldStatus, Task.STATUS_CANCELLED, 
                publisherId, TaskStatusLog.TYPE_PUBLISHER, "发布者取消任务");
        
        return true;
    }

    /**
     * 拒绝任务（发布者验收不通过，任务回退到进行中）
     * 
     * @param taskId 任务ID
     * @param publisherId 发布者ID
     * @param reason 拒绝原因
     * @return 是否更新成功
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean rejectTaskWithLog(Long taskId, Long publisherId, String reason) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            return false;
        }
        
        // 验证是否为任务的发布者
        if (!publisherId.equals(task.getPublisherId())) {
            return false;
        }
        
        // 状态校验：只有待验收的任务可以拒绝
        if (task.getStatus() != Task.STATUS_PENDING) {
            return false;
        }
        
        Integer oldStatus = task.getStatus();
        
        // 更新任务状态（回退到进行中）
        task.setStatus(Task.STATUS_IN_PROGRESS);
        taskMapper.updateById(task);
        
        // 更新 Redis 状态
        redisTemplate.opsForValue().set(TASK_STATUS_KEY + taskId, "1");
        
        // 记录状态变更日志
        logStatusChange(taskId, oldStatus, Task.STATUS_IN_PROGRESS, 
                publisherId, TaskStatusLog.TYPE_PUBLISHER, "验收不通过: " + reason);
        
        return true;
    }

    /**
     * 记录状态变更日志
     */
    private void logStatusChange(Long taskId, Integer fromStatus, Integer toStatus,
                                 Long operatorId, String operatorType, String remark) {
        TaskStatusLog log = new TaskStatusLog();
        log.setTaskId(taskId);
        log.setFromStatus(fromStatus);
        log.setToStatus(toStatus);
        log.setOperatorId(operatorId);
        log.setOperatorType(operatorType);
        log.setRemark(remark);
        statusLogMapper.insert(log);
    }
}
