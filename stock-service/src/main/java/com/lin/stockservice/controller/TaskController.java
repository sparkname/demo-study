package com.lin.stockservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lin.stockservice.common.Result;
import com.lin.stockservice.dto.TaskCreateDTO;
import com.lin.stockservice.dto.TaskVO;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.feign.UserFeignClient;
import com.lin.stockservice.feign.WalletFeignClient;
import com.lin.stockservice.service.MinioService;
import com.lin.stockservice.service.TaskService;
import com.lin.stockservice.service.TaskStatusService;
import io.seata.spring.annotation.GlobalTransactional;
import jakarta.annotation.Resource;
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
    private TaskStatusService taskStatusService;

    @Autowired
    private MinioService minioService;

    @Autowired(required = false)
    private com.lin.stockservice.service.RecommendService recommendService;

    @Resource
    private WalletFeignClient walletFeignClient;

    @Resource
    private UserFeignClient userFeignClient;

    /**
     * 发布任务
     */
    @PostMapping("/publish")
    @GlobalTransactional(name = "publish-task", rollbackFor = Exception.class)
    public Result<Map<String, Object>> publishTask(
            @RequestBody TaskCreateDTO dto,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        // --- 🔍 调试日志 START ---
        System.out.println("\n==========【发布任务调试】==========");
        System.out.println("1. Header X-User-Id: " + headerUserId);
        System.out.println("2. StpUtil.isLogin(): " + StpUtil.isLogin());
        if (StpUtil.isLogin()) {
            System.out.println("3. StpUtil ID: " + StpUtil.getLoginId());
        }
        // --- 🔍 调试日志 END ---

        // 优先使用 Gateway 传递的 X-User-Id header
        Long publisherId;
        if (headerUserId != null) {
            publisherId = headerUserId;
        } else if (StpUtil.isLogin()) {
            publisherId = StpUtil.getLoginIdAsLong();
        } else {
            return Result.error("未登录");
        }

        System.out.println("✅ 最终决定使用的 publisherId: " + publisherId);

        // 1. 调用钱包服务冻结赏金
        Map<String, Object> freezeResult = walletFeignClient.freezeBalance(
                publisherId, dto.getBounty(), null);

        if (freezeResult == null || !Boolean.TRUE.equals(freezeResult.get("success"))) {
            // 如果有错误消息，返回具体的错误
            String msg = freezeResult != null ? (String) freezeResult.get("message") : "余额不足";
            return Result.error(msg);
        }

        // 2. 创建任务
        Task task = taskService.createTask(publisherId, dto);

        // 3. 更新钱包记录的任务ID
        // 3. 【关键修复】解决 java.lang.ClassCastException: Integer cannot be cast to Long
        // 使用 toString() 再转 Long，最安全的方法
        Object transIdObj = freezeResult.get("transactionId");
        Long transactionId = Long.valueOf(transIdObj.toString());

        walletFeignClient.updateTransactionTaskId(transactionId, task.getId());

        Map<String, Object> data = new HashMap<>();
        data.put("taskId", task.getId());
        return Result.success("任务发布成功", data);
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
     * 使用 Sentinel 限流保护
     */
    @PostMapping("/{taskId}/grab")
    @SentinelResource(value = "grabTask", blockHandler = "grabTaskBlockHandler")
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

        // Service 层会检查发布者和任务状态
        return taskService.grabTask(taskId, hunterId);
    }

    /**
     * 抢单限流降级处理
     */
    public Map<String, Object> grabTaskBlockHandler(Long taskId, Long headerUserId, BlockException ex) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "🔥 系统繁忙，请稍后再试");
        return result;
    }

    /**
     * 提交任务（猎人完成后点击提交）
     * 使用 TaskStatusService 确保状态变更的完整性
     */
    @PostMapping("/{taskId}/submit")
    public Map<String, Object> submitTask(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Map<String, Object> result = new HashMap<>();
        Long hunterId = headerUserId;

        if (hunterId == null) {
            result.put("success", false);
            result.put("message", "未登录");
            return result;
        }

        boolean success = taskStatusService.submitTaskWithLog(taskId, hunterId);
        result.put("success", success);
        result.put("message", success ? "已提交，等待发布者验收" : "提交失败，请检查任务状态");
        return result;
    }

    /**
     * 验收任务（发布者确认任务完成）
     * ★★★ 使用 Seata 分布式事务 ★★★
     * ★★★ 使用 TaskStatusService 确保业务闭环 ★★★
     */
    // 👇 只是为了完整性，把 confirmTask 里的支付逻辑的 Feign 调用也确认一下
    @PostMapping("/{taskId}/confirm")
    @GlobalTransactional(name = "confirm-task-tx", rollbackFor = Exception.class)
    public Map<String, Object> confirmTask(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        // ... 前面逻辑略 ...

        Map<String, Object> result = new HashMap<>();
        Long publisherId = headerUserId; // 临时补全变量，实际请用你原来的代码
        if (publisherId == null) {
            result.put("success", false);
            return result;
        }
        Task task = taskService.getTaskById(taskId);
        if (task == null) {
            return result;
        } // 简化校验

        boolean confirmed = taskStatusService.confirmTaskWithLog(taskId, publisherId);
        if (!confirmed) {
            result.put("success", false);
            result.put("message", "验收失败");
            return result;
        }

        // 调用钱包服务
        Map<String, Object> payResult = walletFeignClient.payToHunter(
                publisherId, task.getHunterId(), task.getBounty(), taskId);

        if (payResult == null || !Boolean.TRUE.equals(payResult.get("success"))) {
            throw new RuntimeException("资金结算失败");
        }

        // 4. 【关键修复】更新信誉分，防止 Long 转 Integer 报错（如果有的话）
        // 如果 userFeignClient.updateReputation 也是 Feign 调用，这里用 @Resource 注入的就能跑通
        userFeignClient.updateReputation(task.getHunterId(), 2);

        result.put("success", true);
        result.put("message", "验收完成");
        return result;
    }

    /**
     * 取消任务
     * ★★★ 使用 Seata 分布式事务 ★★★
     * ★★★ 使用 TaskStatusService 确保业务闭环 ★★★
     */
    @PostMapping("/{taskId}/cancel")
    @GlobalTransactional(name = "cancel-task-tx", rollbackFor = Exception.class)
    public Map<String, Object> cancelTask(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Map<String, Object> result = new HashMap<>();
        Long publisherId = headerUserId;

        if (publisherId == null) {
            result.put("success", false);
            result.put("message", "未登录");
            return result;
        }

        Task task = taskService.getTaskById(taskId);
        if (task == null) {
            result.put("success", false);
            result.put("message", "任务不存在");
            return result;
        }

        // 1. 取消任务（带日志记录）
        boolean cancelled = taskStatusService.cancelTaskWithLog(taskId, publisherId);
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
     * 删除任务记录
     * 只有已完成或已取消的任务才能删除
     * 只有任务的发布者或接单者可以删除
     */
    @PostMapping("/{taskId}/delete")
    public Result<String> deleteTask(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Long userId = headerUserId;
        if (userId == null) {
            return Result.error("未登录");
        }

        Task task = taskService.getTaskById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }

        // 只有发布者或接单者可以删除
        boolean isPublisher = userId.equals(task.getPublisherId());
        boolean isHunter = userId.equals(task.getHunterId());
        if (!isPublisher && !isHunter) {
            return Result.error("您没有权限删除此任务");
        }

        // 只有已完成或已取消的任务才能删除
        if (task.getStatus() != Task.STATUS_COMPLETED && task.getStatus() != Task.STATUS_CANCELLED) {
            return Result.error("只能删除已完成或已取消的任务");
        }

        boolean deleted = taskService.deleteTask(taskId);
        if (deleted) {
            return Result.success("任务记录已删除");
        } else {
            return Result.error("删除失败");
        }
    }

    /**
     * 拒绝验收（发布者验收不通过）
     * 任务回退到进行中状态
     */
    @PostMapping("/{taskId}/reject")
    public Map<String, Object> rejectTask(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId,
            @RequestBody(required = false) Map<String, String> requestBody) {
        Map<String, Object> result = new HashMap<>();
        Long publisherId = headerUserId;

        if (publisherId == null) {
            result.put("success", false);
            result.put("message", "未登录");
            return result;
        }

        String reason = requestBody != null ? requestBody.get("reason") : "验收不通过";

        boolean rejected = taskStatusService.rejectTaskWithLog(taskId, publisherId, reason);
        result.put("success", rejected);
        result.put("message", rejected ? "已拒绝验收，任务回退到进行中" : "拒绝失败，请检查任务状态");
        return result;
    }

    /**
     * 获取任务详情（包含发布者详细信息）
     */
    @GetMapping("/{taskId}")
    public Result<TaskVO> getTaskDetail(
            @PathVariable("taskId") Long taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Task task = taskService.getTaskById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }
        // 增加浏览量（可选：存入 Redis 或数据库）
        taskService.incrementViewCount(taskId);

        // 记录用户浏览行为（用于推荐系统）
        if (headerUserId != null && recommendService != null) {
            try {
                recommendService.recordBehavior(headerUserId, taskId,
                        com.lin.stockservice.entity.UserTaskBehavior.BEHAVIOR_VIEW,
                        task.getCategory());
            } catch (Exception e) {
                // 不影响主流程
                System.err.println("记录浏览行为失败: " + e.getMessage());
            }
        }

        // 返回包含发布者详情的 TaskVO
        return Result.success(taskService.toTaskVOWithPublisher(task));
    }

    /**
     * 获取任务列表（通用接口）- 前端H5调用
     * 支持排序和多维度筛选
     */
    @GetMapping("/list")
    public Result<Map<String, Object>> getTaskList(
            @RequestParam(value = "pageNum", defaultValue = "1") int page,
            @RequestParam(value = "page", defaultValue = "1") int pageAlt,
            @RequestParam(value = "pageSize", defaultValue = "10") int size,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "sortBy", required = false) String sortBy,
            @RequestParam(value = "campus", required = false) String campus,
            @RequestParam(value = "minBounty", required = false) Double minBounty,
            @RequestParam(value = "maxBounty", required = false) Double maxBounty,
            @RequestParam(value = "deadline", required = false) String deadline) {

        // 兼容不同的页码参数名
        int actualPage = page > 1 ? page : pageAlt;

        System.out.println("📋【任务列表查询】page=" + actualPage + ", size=" + size +
                ", category=" + category + ", sortBy=" + sortBy + ", campus=" + campus +
                ", bounty=[" + minBounty + "," + maxBounty + "], deadline=" + deadline);

        // 调用支持多维度筛选的查询方法
        Page<Task> taskPage = taskService.getTaskListWithFilter(
                actualPage, size, category, sortBy, campus, minBounty, maxBounty, deadline);

        List<TaskVO> taskVOList = taskPage.getRecords().stream()
                .map(task -> taskService.toTaskVOWithPublisher(task))
                .collect(Collectors.toList());

        Map<String, Object> data = new HashMap<>();
        data.put("list", taskVOList);
        data.put("total", taskPage.getTotal());
        data.put("current", taskPage.getCurrent());
        data.put("size", taskPage.getSize());
        data.put("pages", taskPage.getPages());

        return Result.success(data);
    }

    /**
     * 获取待抢任务列表（分页）
     */
    @GetMapping("/waiting")
    public Result<Map<String, Object>> getWaitingTasks(
            @RequestParam(value = "current", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "category", required = false) String category) {

        Page<Task> taskPage = taskService.getWaitingTasks(page, size, category);

        List<TaskVO> voList = taskPage.getRecords().stream()
                .map(taskService::toTaskVO)
                .collect(Collectors.toList());

        Map<String, Object> data = new HashMap<>();
        data.put("records", voList);
        data.put("total", taskPage.getTotal());
        data.put("pages", taskPage.getPages());
        return Result.success(data);
    }

    /**
     * 获取我发布的任务
     */
    @GetMapping("/my/published")
    public Result<List<TaskVO>> getMyPublishedTasks(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        // --- 🔍 调试日志 START ---
        System.out.println("\n==========【查询我的任务调试】==========");
        System.out.println("1. Header X-User-Id: " + headerUserId);
        System.out.println("2. StpUtil.isLogin(): " + StpUtil.isLogin());
        // --- 🔍 调试日志 END ---

        // 优先使用 Gateway 传递的 X-User-Id header
        Long userId;
        if (headerUserId != null) {
            userId = headerUserId;
        } else if (StpUtil.isLogin()) {
            userId = StpUtil.getLoginIdAsLong();
        } else {
            return Result.error("未登录");
        }

        System.out.println("✅ 正在查询 publisherId = " + userId + " 的任务...");

        List<Task> tasks = taskService.getMyPublishedTasks(userId);
        System.out.println("📊 查询结果数量: " + tasks.size());

        // 转换 VO
        List<TaskVO> voList = tasks.stream()
                .map(task -> taskService.toTaskVO(task))
                .collect(Collectors.toList());

        return Result.success(voList);
    }

    /**
     * 获取我接的任务
     */
    @GetMapping("/my/grabbed")
    public Result<List<TaskVO>> getMyGrabbedTasks(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        // 优先使用 Gateway 传递的 X-User-Id header
        Long userId;
        if (headerUserId != null) {
            userId = headerUserId;
        } else if (StpUtil.isLogin()) {
            userId = StpUtil.getLoginIdAsLong();
        } else {
            return Result.error("未登录");
        }

        List<Task> tasks = taskService.getMyGrabbedTasks(userId);
        List<TaskVO> voList = tasks.stream()
                .map(taskService::toTaskVO)
                .collect(Collectors.toList());

        return Result.success(voList);
    }

    /**
     * 获取任务评价列表
     */
    @GetMapping("/{taskId}/reviews")
    public Result<List<Map<String, Object>>> getTaskReviews(@PathVariable("taskId") Long taskId) {
        List<Map<String, Object>> reviews = taskService.getTaskReviews(taskId);
        return Result.success(reviews);
    }

    /**
     * 发布评价
     */
    @PostMapping("/{taskId}/review")
    public Result<String> addReview(
            @PathVariable("taskId") Long taskId,
            @RequestBody Map<String, Object> params,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Long reviewerId = headerUserId;
        if (reviewerId == null) {
            return Result.error("未登录");
        }

        Task task = taskService.getTaskById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }

        // 只有已完成的任务才能评价
        if (task.getStatus() != 3) {
            return Result.error("只能评价已完成的任务");
        }

        // 只有发布者或接单者可以评价
        if (!task.getPublisherId().equals(reviewerId) && !task.getHunterId().equals(reviewerId)) {
            return Result.error("您没有权限评价此任务");
        }

        Integer score = Integer.parseInt(params.get("score").toString());
        String content = params.get("content") != null ? params.get("content").toString() : "";

        // 确定被评价者
        Long targetId = task.getPublisherId().equals(reviewerId) ? task.getHunterId() : task.getPublisherId();

        boolean success = taskService.addReview(taskId, reviewerId, targetId, score, content);

        if (success) {
            // 更新被评价者的信誉分
            int delta = score >= 4 ? 1 : (score <= 2 ? -2 : 0);
            if (delta != 0) {
                userFeignClient.updateReputation(targetId, delta);
            }
            return Result.success("评价成功");
        } else {
            return Result.error("评价失败，您可能已经评价过了");
        }
    }

    /**
     * 记录任务分享
     */
    @PostMapping("/{taskId}/share")
    public Result<String> shareTask(
            @PathVariable("taskId") Long taskId,
            @RequestParam("shareType") String shareType,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Long userId = headerUserId;
        if (userId == null) {
            // 未登录也可以分享，只是不记录
            return Result.success("分享成功");
        }

        taskService.recordShare(taskId, userId, shareType);
        return Result.success("分享成功");
    }

    /**
     * 获取分享链接
     */
    @GetMapping("/{taskId}/share/link")
    public Result<Map<String, Object>> getShareLink(@PathVariable("taskId") Long taskId) {
        Task task = taskService.getTaskById(taskId);
        if (task == null) {
            return Result.error("任务不存在");
        }

        Map<String, Object> shareInfo = new HashMap<>();
        shareInfo.put("url", "https://uni-bounty.com/task/" + taskId);
        shareInfo.put("title", task.getTitle());
        shareInfo.put("description", task.getDescription());
        shareInfo.put("image", task.getImageUrl());
        shareInfo.put("bounty", task.getBounty());

        return Result.success(shareInfo);
    }

    /**
     * 获取用户任务统计信息
     * 用于"我的"页面显示发布任务数、完成接单数、完成率
     */
    @GetMapping("/user/stats")
    public Result<Map<String, Object>> getUserTaskStats(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {
        Long userId;
        if (headerUserId != null) {
            userId = headerUserId;
        } else if (StpUtil.isLogin()) {
            userId = StpUtil.getLoginIdAsLong();
        } else {
            return Result.error("未登录");
        }

        // 发布任务总数
        long publishCount = taskService.countByPublisherId(userId);

        // 接单总数
        long receiveCount = taskService.countByHunterId(userId);

        // 完成的接单数
        long completeCount = taskService.countCompletedByHunterId(userId);

        // 完成率（完成的接单数 / 接单总数）
        double completeRate = receiveCount > 0 ? Math.round((double) completeCount / receiveCount * 1000) / 10.0 : 0.0;

        Map<String, Object> stats = new HashMap<>();
        stats.put("publishCount", publishCount);
        stats.put("receiveCount", receiveCount);
        stats.put("completeCount", completeCount);
        stats.put("completeRate", completeRate);

        return Result.success(stats);
    }

    /**
     * 同步所有任务状态到 Redis（管理员/调试用）
     * 修复 Redis 与数据库状态不一致导致的抢单失败问题
     */
    @PostMapping("/admin/sync-redis")
    public Result<Map<String, Object>> syncAllTaskStatusToRedis() {
        Map<String, Object> result = taskService.syncAllTaskStatusToRedis();
        if (Boolean.TRUE.equals(result.get("success"))) {
            return Result.success(result);
        } else {
            return Result.error((String) result.get("message"));
        }
    }

    /**
     * 重置单个任务的 Redis 状态（管理员/调试用）
     */
    @PostMapping("/admin/reset-status/{taskId}")
    public Result<Map<String, Object>> resetTaskRedisStatus(@PathVariable("taskId") Long taskId) {
        Map<String, Object> result = taskService.resetTaskRedisStatus(taskId);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return Result.success(result);
        } else {
            return Result.error((String) result.get("message"));
        }
    }
}
