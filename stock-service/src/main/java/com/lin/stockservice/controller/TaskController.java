package com.lin.stockservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lin.stockservice.dto.TaskCreateDTO;
import com.lin.stockservice.dto.TaskVO;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.feign.UserFeignClient;
import com.lin.stockservice.feign.WalletFeignClient;
import com.lin.stockservice.service.MinioService;
import com.lin.stockservice.service.TaskService;
import io.seata.spring.annotation.GlobalTransactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Uni-Bounty 任务控制器
 * 提供任务发布、抢单、验收等核心功能
 */
@RestController
@RequestMapping(value = "/task", produces = MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8")
public class TaskController {

    @Autowired
    private TaskService taskService;

    @Autowired
    private MinioService minioService;

    @Autowired
    private WalletFeignClient walletFeignClient;

    @Autowired
    private UserFeignClient userFeignClient;

    /**
     * 发布任务
     */
    @PostMapping("/publish")
    public Map<String, Object> publishTask(
            @RequestBody TaskCreateDTO dto,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Map<String, Object> result = new HashMap<>();
        
        // 从 Gateway 传递的 Header 获取用户ID
        Long publisherId = headerUserId;
        
        // 1. 调用钱包服务冻结赏金
        Map<String, Object> freezeResult = walletFeignClient.freezeBalance(
                publisherId, dto.getBounty(), null);
        
        if (freezeResult == null || !Boolean.TRUE.equals(freezeResult.get("success"))) {
            result.put("success", false);
            result.put("message", "余额不足，无法发布任务");
            return result;
        }

        // 2. 创建任务
        Task task = taskService.createTask(publisherId, dto);
        
        // 3. 更新钱包记录的任务ID
        walletFeignClient.updateTransactionTaskId(
                (Long) freezeResult.get("transactionId"), task.getId());

        result.put("success", true);
        result.put("message", "任务发布成功");
        result.put("taskId", task.getId());
        return result;
    }

    /**
     * 上传任务图片
     */
    @PostMapping("/{taskId}/uploadImage")
    public Map<String, Object> uploadImage(@PathVariable("taskId") Long taskId,
                                           @RequestParam("file") MultipartFile file) {
        Map<String, Object> result = new HashMap<>();
        try {
            String imageUrl = minioService.uploadFile(file);
            taskService.updateTaskImage(taskId, imageUrl);
            result.put("success", true);
            result.put("imageUrl", imageUrl);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "图片上传失败: " + e.getMessage());
        }
        return result;
    }

    /**
     * 🔥🔥🔥 抢单接口 🔥🔥🔥
     * 这是整个系统的核心！高并发场景
     */
    @PostMapping("/{taskId}/grab")
    public Map<String, Object> grabTask(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        // 从 Gateway 传递的 Header 获取用户ID
        Long hunterId = headerUserId;
        
        if (hunterId == null) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "未登录");
            return result;
        }
        
        // 不能抢自己发布的任务
        Task task = taskService.getTaskById(taskId);
        if (task != null && hunterId.equals(task.getPublisherId())) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "不能抢自己发布的任务");
            return result;
        }
        
        return taskService.grabTask(taskId, hunterId);
    }

    /**
     * 提交任务（猎人完成后点击提交）
     */
    @PostMapping("/{taskId}/submit")
    public Map<String, Object> submitTask(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Map<String, Object> result = new HashMap<>();
        Long hunterId = headerUserId;
        
        boolean success = taskService.submitTask(taskId, hunterId);
        result.put("success", success);
        result.put("message", success ? "已提交，等待发布者验收" : "提交失败");
        return result;
    }

    /**
     * 验收任务（发布者确认任务完成）
     * ★★★ 使用 Seata 分布式事务 ★★★
     */
    @PostMapping("/{taskId}/confirm")
    @GlobalTransactional(name = "confirm-task-tx", rollbackFor = Exception.class)
    public Map<String, Object> confirmTask(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Map<String, Object> result = new HashMap<>();
        Long publisherId = headerUserId;
        
        Task task = taskService.getTaskById(taskId);
        if (task == null) {
            result.put("success", false);
            result.put("message", "任务不存在");
            return result;
        }
        
        // 1. 更新任务状态为已完成
        boolean confirmed = taskService.confirmTask(taskId, publisherId);
        if (!confirmed) {
            result.put("success", false);
            result.put("message", "验收失败，请检查任务状态");
            return result;
        }
        
        // 2. 调用钱包服务，将冻结的赏金打给猎人
        Map<String, Object> payResult = walletFeignClient.payToHunter(
                publisherId, task.getHunterId(), task.getBounty(), taskId);
        
        if (payResult == null || !Boolean.TRUE.equals(payResult.get("success"))) {
            // 如果钱包操作失败，Seata 会自动回滚任务状态
            throw new RuntimeException("资金结算失败: " + 
                    (payResult != null ? payResult.get("message") : "钱包服务异常"));
        }

        // 3. 更新双方信誉分
        userFeignClient.updateReputation(task.getHunterId(), 2);  // 猎人 +2
        
        result.put("success", true);
        result.put("message", "验收完成，赏金已打入猎人账户");
        return result;
    }

    /**
     * 取消任务
     * ★★★ 使用 Seata 分布式事务 ★★★
     */
    @PostMapping("/{taskId}/cancel")
    @GlobalTransactional(name = "cancel-task-tx", rollbackFor = Exception.class)
    public Map<String, Object> cancelTask(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Map<String, Object> result = new HashMap<>();
        Long publisherId = headerUserId;
        
        Task task = taskService.getTaskById(taskId);
        if (task == null) {
            result.put("success", false);
            result.put("message", "任务不存在");
            return result;
        }
        
        // 1. 取消任务
        boolean cancelled = taskService.cancelTask(taskId, publisherId);
        if (!cancelled) {
            result.put("success", false);
            result.put("message", "取消失败，只有待抢单状态的任务可以取消");
            return result;
        }
        
        // 2. 调用钱包服务，解冻赏金
        Map<String, Object> refundResult = walletFeignClient.refundFreeze(
                publisherId, task.getBounty(), taskId);
        
        if (refundResult == null || !Boolean.TRUE.equals(refundResult.get("success"))) {
            throw new RuntimeException("退款失败");
        }

        result.put("success", true);
        result.put("message", "任务已取消，赏金已退回");
        return result;
    }

    /**
     * 获取任务详情
     */
    @GetMapping("/{taskId}")
    public Map<String, Object> getTaskDetail(@PathVariable("taskId") Long taskId) {
        Map<String, Object> result = new HashMap<>();
        Task task = taskService.getTaskById(taskId);
        if (task == null) {
            result.put("success", false);
            result.put("message", "任务不存在");
            return result;
        }
        result.put("success", true);
        result.put("data", taskService.toTaskVO(task));
        return result;
    }

    /**
     * 获取待抢任务列表（分页）
     */
    @GetMapping("/waiting")
    public Map<String, Object> getWaitingTasks(
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "category", required = false) String category) {
        
        Map<String, Object> result = new HashMap<>();
        Page<Task> taskPage = taskService.getWaitingTasks(page, size, category);
        
        List<TaskVO> voList = taskPage.getRecords().stream()
                .map(taskService::toTaskVO)
                .collect(Collectors.toList());
        
        result.put("success", true);
        result.put("data", voList);
        result.put("total", taskPage.getTotal());
        result.put("pages", taskPage.getPages());
        return result;
    }

    /**
     * 获取我发布的任务
     */
    @GetMapping("/my/published")
    public Map<String, Object> getMyPublishedTasks(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Map<String, Object> result = new HashMap<>();
        Long userId = headerUserId;
        
        List<Task> tasks = taskService.getMyPublishedTasks(userId);
        List<TaskVO> voList = tasks.stream()
                .map(taskService::toTaskVO)
                .collect(Collectors.toList());
        
        result.put("success", true);
        result.put("data", voList);
        return result;
    }

    /**
     * 获取我接的任务
     */
    @GetMapping("/my/grabbed")
    public Map<String, Object> getMyGrabbedTasks(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Map<String, Object> result = new HashMap<>();
        Long userId = headerUserId;
        
        List<Task> tasks = taskService.getMyGrabbedTasks(userId);
        List<TaskVO> voList = tasks.stream()
                .map(taskService::toTaskVO)
                .collect(Collectors.toList());
        
        result.put("success", true);
        result.put("data", voList);
        return result;
    }
}
