package com.lin.stockservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lin.stockservice.entity.Report;
import com.lin.stockservice.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 举报接口控制器
 */
@RestController
@RequestMapping("/report")
public class ReportController {

    @Autowired
    private ReportService reportService;

    /**
     * 获取举报原因选项
     * GET /report/reasons?type=TASK
     */
    @GetMapping("/reasons")
    public Map<String, Object> getReportReasons(
            @RequestParam(value = "type", defaultValue = "TASK") String type) {

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);

        if ("USER".equals(type)) {
            result.put("reasons", ReportService.USER_REASONS);
        } else {
            result.put("reasons", ReportService.TASK_REASONS);
        }

        return result;
    }

    /**
     * 提交举报
     * POST /report
     * Body: { "targetType": "TASK", "targetId": 1, "reason": "虚假信息", "description":
     * "详细说明" }
     */
    @PostMapping
    public Map<String, Object> submitReport(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        Long userId = headerUserId;
        if (userId == null) {
            try {
                userId = StpUtil.getLoginIdAsLong();
            } catch (Exception e) {
                result.put("success", false);
                result.put("message", "请先登录");
                return result;
            }
        }

        String targetType = (String) body.get("targetType");
        Long targetId = Long.valueOf(body.get("targetId").toString());
        String reason = (String) body.get("reason");
        String description = (String) body.get("description");

        if (targetType == null || targetId == null || reason == null) {
            result.put("success", false);
            result.put("message", "参数不完整");
            return result;
        }

        try {
            Report report = reportService.submitReport(userId, targetType, targetId, reason, description);

            if (report != null) {
                result.put("success", true);
                result.put("message", "举报已提交，我们将尽快处理");
                result.put("reportId", report.getId());
            } else {
                result.put("success", false);
                result.put("message", "您已举报过该内容，请勿重复举报");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "提交失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 获取我的举报记录
     * GET /report/my
     */
    @GetMapping("/my")
    public Map<String, Object> getMyReports(
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        Long userId = headerUserId;
        if (userId == null) {
            try {
                userId = StpUtil.getLoginIdAsLong();
            } catch (Exception e) {
                result.put("success", false);
                result.put("message", "请先登录");
                return result;
            }
        }

        List<Report> reports = reportService.getMyReports(userId);
        result.put("success", true);
        result.put("data", reports);

        return result;
    }

    /**
     * 获取举报列表（管理员）
     * GET /report/list?status=0&page=1&size=10
     */
    @GetMapping("/list")
    public Map<String, Object> getReportList(
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        // TODO: 验证管理员权限

        Page<Report> reportPage = reportService.getReportList(status, page, size);

        result.put("success", true);
        result.put("data", reportPage.getRecords());
        result.put("total", reportPage.getTotal());
        result.put("pages", reportPage.getPages());

        return result;
    }

    /**
     * 处理举报（管理员）
     * POST /report/{reportId}/handle
     * Body: { "resultStatus": 1, "handleResult": "已处理，封禁违规用户" }
     */
    @PostMapping("/{reportId}/handle")
    public Map<String, Object> handleReport(
            @PathVariable("reportId") Long reportId,
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        Long handlerId = headerUserId;
        if (handlerId == null) {
            result.put("success", false);
            result.put("message", "未登录");
            return result;
        }

        // TODO: 验证管理员权限

        Integer resultStatus = Integer.valueOf(body.get("resultStatus").toString());
        String handleResult = (String) body.get("handleResult");

        boolean success = reportService.handleReport(reportId, handlerId, resultStatus, handleResult);

        result.put("success", success);
        result.put("message", success ? "处理成功" : "处理失败");

        return result;
    }
}
