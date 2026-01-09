package com.lin.stockservice.controller;

import com.lin.stockservice.service.AnalyticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 📊 数据分析控制器
 * 提供数据大屏所需的各类统计数据
 */
@RestController
@RequestMapping("/analytics")
public class AnalyticsController {

    @Autowired
    private AnalyticsService analyticsService;

    /**
     * 📊 获取总览数据
     * 包括今日数据和总计数据
     */
    @GetMapping("/overview")
    public Map<String, Object> getOverview() {
        try {
            return analyticsService.getOverview();
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "获取总览数据失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 🗺️ 获取任务热力图数据
     * 返回任务地理位置分布
     */
    @GetMapping("/heatmap")
    public Map<String, Object> getHeatmap() {
        try {
            return analyticsService.getHeatmapData();
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "获取热力图数据失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 📈 获取转化漏斗数据
     * 
     * @param period 时间范围：today/7d/30d/90d/all
     */
    @GetMapping("/funnel")
    public Map<String, Object> getFunnel(
            @RequestParam(required = false, defaultValue = "7d") String period) {
        try {
            return analyticsService.getFunnelData(period);
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "获取漏斗数据失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 👤 获取用户画像分布
     * 统计土豪/肝帝/均衡型/新手用户比例
     */
    @GetMapping("/user-portrait")
    public Map<String, Object> getUserPortrait() {
        try {
            return analyticsService.getUserPortrait();
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "获取用户画像失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 📉 获取趋势数据
     * 
     * @param period 时间范围：7d/30d/90d
     * @param metric 指标：published/grabbed/completed
     */
    @GetMapping("/trend")
    public Map<String, Object> getTrend(
            @RequestParam(required = false, defaultValue = "7d") String period,
            @RequestParam(required = false, defaultValue = "published") String metric) {
        try {
            return analyticsService.getTrendData(period, metric);
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "获取趋势数据失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 🥧 获取任务分类分布
     */
    @GetMapping("/category")
    public Map<String, Object> getCategoryDistribution() {
        try {
            return analyticsService.getCategoryDistribution();
        } catch (Exception e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", "获取分类分布失败: " + e.getMessage());
            return result;
        }
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("service", "Analytics Service");
        result.put("status", "running");
        result.put("features", java.util.List.of(
                "数据总览 (Overview)",
                "热力图 (Heatmap)",
                "转化漏斗 (Funnel)",
                "用户画像 (User Portrait)",
                "趋势图 (Trend)"));
        return result;
    }
}
