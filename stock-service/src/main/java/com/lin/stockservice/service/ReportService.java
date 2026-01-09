package com.lin.stockservice.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.stockservice.entity.Report;
import com.lin.stockservice.mapper.ReportMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 举报服务
 */
@Service
public class ReportService extends ServiceImpl<ReportMapper, Report> {

    @Autowired
    private ReportMapper reportMapper;

    // 举报原因枚举
    public static final String[] TASK_REASONS = {
            "虚假信息",
            "涉及违法",
            "存在欺诈",
            "骚扰信息",
            "其他问题"
    };

    public static final String[] USER_REASONS = {
            "冒充他人",
            "恶意行为",
            "垃圾信息",
            "违规操作",
            "其他问题"
    };

    /**
     * 提交举报
     */
    @Transactional
    public Report submitReport(Long reporterId, String targetType, Long targetId,
            String reason, String description) {
        // 检查是否已举报过（同一用户对同一目标）
        QueryWrapper<Report> checkWrapper = new QueryWrapper<>();
        checkWrapper.eq("reporter_id", reporterId);
        checkWrapper.eq("target_type", targetType);
        checkWrapper.eq("target_id", targetId);
        checkWrapper.eq("status", 0); // 只检查待处理的

        if (reportMapper.selectCount(checkWrapper) > 0) {
            return null; // 已举报过
        }

        Report report = new Report();
        report.setReporterId(reporterId);
        report.setTargetType(targetType);
        report.setTargetId(targetId);
        report.setReason(reason);
        report.setDescription(description);
        report.setStatus(0); // 待处理

        reportMapper.insert(report);

        System.out.println("🚨 新举报: " + targetType + " #" + targetId +
                " 原因: " + reason + " 举报人: " + reporterId);

        return report;
    }

    /**
     * 获取举报列表（管理员用）
     */
    public Page<Report> getReportList(Integer status, int page, int size) {
        Page<Report> pageParam = new Page<>(page, size);
        QueryWrapper<Report> wrapper = new QueryWrapper<>();

        if (status != null) {
            wrapper.eq("status", status);
        }

        wrapper.orderByDesc("create_time");

        return reportMapper.selectPage(pageParam, wrapper);
    }

    /**
     * 处理举报
     */
    @Transactional
    public boolean handleReport(Long reportId, Long handlerId, Integer resultStatus, String handleResult) {
        Report report = reportMapper.selectById(reportId);
        if (report == null || report.getStatus() != 0) {
            return false;
        }

        report.setStatus(resultStatus); // 1-已处理, 2-已驳回
        report.setHandlerId(handlerId);
        report.setHandleResult(handleResult);
        report.setHandleTime(LocalDateTime.now());

        reportMapper.updateById(report);

        return true;
    }

    /**
     * 获取我的举报记录
     */
    public List<Report> getMyReports(Long userId) {
        QueryWrapper<Report> wrapper = new QueryWrapper<>();
        wrapper.eq("reporter_id", userId);
        wrapper.orderByDesc("create_time");
        return reportMapper.selectList(wrapper);
    }

    /**
     * 获取某目标的举报数量
     */
    public int getReportCount(String targetType, Long targetId) {
        QueryWrapper<Report> wrapper = new QueryWrapper<>();
        wrapper.eq("target_type", targetType);
        wrapper.eq("target_id", targetId);
        return Math.toIntExact(reportMapper.selectCount(wrapper));
    }
}
