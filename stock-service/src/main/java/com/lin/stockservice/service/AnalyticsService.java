package com.lin.stockservice.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.mapper.TaskMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 数据分析服务
 * 提供统计数据、热力图、转化漏斗、用户画像等功能
 */
@Service
public class AnalyticsService {

    @Autowired
    private TaskMapper taskMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private static final String ANALYTICS_CACHE_PREFIX = "analytics:";

    /**
     * 📊 获取总览数据
     */
    public Map<String, Object> getOverview() {
        Map<String, Object> result = new HashMap<>();

        // 尝试从缓存获取
        String cacheKey = ANALYTICS_CACHE_PREFIX + "overview:" + LocalDate.now();
        String cached = redisTemplate.opsForValue().get(cacheKey);

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = todayStart.plusDays(1);

        // 今日数据
        QueryWrapper<Task> todayWrapper = new QueryWrapper<>();
        todayWrapper.ge("create_time", todayStart).lt("create_time", todayEnd);
        long todayPublished = taskMapper.selectCount(todayWrapper);

        QueryWrapper<Task> todayGrabbedWrapper = new QueryWrapper<>();
        todayGrabbedWrapper.ge("grab_time", todayStart).lt("grab_time", todayEnd).isNotNull("hunter_id");
        long todayGrabbed = taskMapper.selectCount(todayGrabbedWrapper);

        QueryWrapper<Task> todayCompletedWrapper = new QueryWrapper<>();
        todayCompletedWrapper.ge("complete_time", todayStart).lt("complete_time", todayEnd)
                .eq("status", Task.STATUS_COMPLETED);
        long todayCompleted = taskMapper.selectCount(todayCompletedWrapper);

        // 今日 GMV
        BigDecimal todayGMV = calculateTodayGMV();

        // 总计数据
        long totalTasks = taskMapper.selectCount(null);

        QueryWrapper<Task> completedWrapper = new QueryWrapper<>();
        completedWrapper.eq("status", Task.STATUS_COMPLETED);
        long totalCompleted = taskMapper.selectCount(completedWrapper);

        // 待处理任务
        QueryWrapper<Task> waitingWrapper = new QueryWrapper<>();
        waitingWrapper.eq("status", Task.STATUS_WAITING);
        long waitingTasks = taskMapper.selectCount(waitingWrapper);

        QueryWrapper<Task> inProgressWrapper = new QueryWrapper<>();
        inProgressWrapper.eq("status", Task.STATUS_IN_PROGRESS);
        long inProgressTasks = taskMapper.selectCount(inProgressWrapper);

        result.put("success", true);
        result.put("today", Map.of(
                "published", todayPublished,
                "grabbed", todayGrabbed,
                "completed", todayCompleted,
                "gmv", todayGMV));
        result.put("total", Map.of(
                "tasks", totalTasks,
                "completed", totalCompleted,
                "waiting", waitingTasks,
                "inProgress", inProgressTasks));
        result.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        // 缓存5分钟
        redisTemplate.opsForValue().set(cacheKey, "cached", 5, TimeUnit.MINUTES);

        return result;
    }

    /**
     * 🗺️ 获取任务热力图数据
     */
    public Map<String, Object> getHeatmapData() {
        Map<String, Object> result = new HashMap<>();

        // 获取有效任务的地理位置分布
        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.eq("status", Task.STATUS_WAITING)
                .isNotNull("latitude")
                .isNotNull("longitude");

        List<Task> tasks = taskMapper.selectList(wrapper);

        // 按区域聚合
        Map<String, Integer> areaCount = new HashMap<>();
        List<Map<String, Object>> heatmapPoints = new ArrayList<>();

        for (Task task : tasks) {
            if (task.getLatitude() != null && task.getLongitude() != null) {
                Map<String, Object> point = new HashMap<>();
                point.put("lat", task.getLatitude());
                point.put("lng", task.getLongitude());
                point.put("count", 1);
                point.put("location", task.getLocation());
                heatmapPoints.add(point);

                // 区域统计（简化：按 location 分组）
                String location = task.getLocation() != null ? task.getLocation() : "未知区域";
                areaCount.merge(location, 1, Integer::sum);
            }
        }

        // 热门区域 Top 5
        List<Map<String, Object>> hotAreas = areaCount.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .limit(5)
                .map(e -> Map.<String, Object>of("area", e.getKey(), "count", e.getValue()))
                .toList();

        result.put("success", true);
        result.put("points", heatmapPoints);
        result.put("hotAreas", hotAreas);
        result.put("totalTasks", tasks.size());

        return result;
    }

    /**
     * 📈 获取转化漏斗数据
     */
    public Map<String, Object> getFunnelData(String period) {
        Map<String, Object> result = new HashMap<>();

        LocalDateTime startTime = getStartTimeByPeriod(period);

        // 1. 发布量（浏览量用发布量*10模拟）
        QueryWrapper<Task> publishWrapper = new QueryWrapper<>();
        if (startTime != null) {
            publishWrapper.ge("create_time", startTime);
        }
        long published = taskMapper.selectCount(publishWrapper);
        long viewCount = published * 10; // 模拟浏览量

        // 2. 抢单量
        QueryWrapper<Task> grabWrapper = new QueryWrapper<>();
        if (startTime != null) {
            grabWrapper.ge("create_time", startTime);
        }
        grabWrapper.isNotNull("hunter_id");
        long grabbed = taskMapper.selectCount(grabWrapper);

        // 3. 完成量
        QueryWrapper<Task> completeWrapper = new QueryWrapper<>();
        if (startTime != null) {
            completeWrapper.ge("create_time", startTime);
        }
        completeWrapper.eq("status", Task.STATUS_COMPLETED);
        long completed = taskMapper.selectCount(completeWrapper);

        // 4. 好评量（假设完成的80%会评价）
        long reviewed = (long) (completed * 0.8);

        List<Map<String, Object>> funnel = new ArrayList<>();
        funnel.add(Map.of("stage", "浏览", "value", viewCount, "rate", "100%"));
        funnel.add(Map.of("stage", "发布", "value", published,
                "rate", String.format("%.1f%%", viewCount > 0 ? published * 100.0 / viewCount : 0)));
        funnel.add(Map.of("stage", "抢单", "value", grabbed,
                "rate", String.format("%.1f%%", published > 0 ? grabbed * 100.0 / published : 0)));
        funnel.add(Map.of("stage", "完成", "value", completed,
                "rate", String.format("%.1f%%", grabbed > 0 ? completed * 100.0 / grabbed : 0)));
        funnel.add(Map.of("stage", "好评", "value", reviewed,
                "rate", String.format("%.1f%%", completed > 0 ? reviewed * 100.0 / completed : 0)));

        result.put("success", true);
        result.put("period", period != null ? period : "all");
        result.put("funnel", funnel);
        result.put("overallConversionRate", String.format("%.2f%%", viewCount > 0 ? completed * 100.0 / viewCount : 0));

        return result;
    }

    /**
     * 👤 获取用户画像分布
     */
    public Map<String, Object> getUserPortrait() {
        Map<String, Object> result = new HashMap<>();

        // 统计用户类型分布
        // 土豪：只发单，发布数 > 接单数*3
        // 肝帝：只接单，接单数 > 发布数*3
        // 均衡型：发布和接单都有

        // 获取发布者统计
        List<Map<String, Object>> publisherStats = taskMapper.selectMaps(
                new QueryWrapper<Task>()
                        .select("publisher_id as userId, COUNT(*) as publishCount")
                        .groupBy("publisher_id"));

        // 获取接单者统计
        List<Map<String, Object>> hunterStats = taskMapper.selectMaps(
                new QueryWrapper<Task>()
                        .select("hunter_id as userId, COUNT(*) as grabCount")
                        .isNotNull("hunter_id")
                        .groupBy("hunter_id"));

        Map<Long, Integer> publishCounts = new HashMap<>();
        Map<Long, Integer> grabCounts = new HashMap<>();

        for (Map<String, Object> stat : publisherStats) {
            Long userId = ((Number) stat.get("userId")).longValue();
            int count = ((Number) stat.get("publishCount")).intValue();
            publishCounts.put(userId, count);
        }

        for (Map<String, Object> stat : hunterStats) {
            if (stat.get("userId") != null) {
                Long userId = ((Number) stat.get("userId")).longValue();
                int count = ((Number) stat.get("grabCount")).intValue();
                grabCounts.put(userId, count);
            }
        }

        // 合并所有用户
        Set<Long> allUsers = new HashSet<>();
        allUsers.addAll(publishCounts.keySet());
        allUsers.addAll(grabCounts.keySet());

        int tuhaoCount = 0; // 土豪
        int gandiCount = 0; // 肝帝
        int balancedCount = 0; // 均衡型
        int newbieCount = 0; // 新手（发布和接单都≤1）

        for (Long userId : allUsers) {
            int pub = publishCounts.getOrDefault(userId, 0);
            int grab = grabCounts.getOrDefault(userId, 0);

            if (pub <= 1 && grab <= 1) {
                newbieCount++;
            } else if (pub > grab * 3) {
                tuhaoCount++;
            } else if (grab > pub * 3) {
                gandiCount++;
            } else {
                balancedCount++;
            }
        }

        List<Map<String, Object>> portrait = new ArrayList<>();
        portrait.add(Map.of("type", "土豪", "description", "主要发布任务", "count", tuhaoCount, "icon", "💰"));
        portrait.add(Map.of("type", "肝帝", "description", "主要接单赚钱", "count", gandiCount, "icon", "🏃"));
        portrait.add(Map.of("type", "均衡型", "description", "发布接单皆可", "count", balancedCount, "icon", "⚖️"));
        portrait.add(Map.of("type", "新手", "description", "刚刚加入平台", "count", newbieCount, "icon", "🌱"));

        result.put("success", true);
        result.put("totalUsers", allUsers.size());
        result.put("portrait", portrait);

        return result;
    }

    /**
     * 📉 获取趋势数据
     */
    public Map<String, Object> getTrendData(String period, String metric) {
        Map<String, Object> result = new HashMap<>();

        int days = switch (period != null ? period : "7d") {
            case "30d" -> 30;
            case "90d" -> 90;
            default -> 7;
        };

        List<Map<String, Object>> trendData = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (int i = days - 1; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = dayStart.plusDays(1);

            long count = 0;

            QueryWrapper<Task> wrapper = new QueryWrapper<>();
            if ("completed".equals(metric)) {
                wrapper.ge("complete_time", dayStart).lt("complete_time", dayEnd)
                        .eq("status", Task.STATUS_COMPLETED);
            } else if ("grabbed".equals(metric)) {
                wrapper.ge("grab_time", dayStart).lt("grab_time", dayEnd)
                        .isNotNull("hunter_id");
            } else {
                // 默认：发布量
                wrapper.ge("create_time", dayStart).lt("create_time", dayEnd);
            }

            count = taskMapper.selectCount(wrapper);

            trendData.add(Map.of(
                    "date", date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                    "label", date.format(DateTimeFormatter.ofPattern("MM-dd")),
                    "value", count));
        }

        result.put("success", true);
        result.put("period", period != null ? period : "7d");
        result.put("metric", metric != null ? metric : "published");
        result.put("data", trendData);

        return result;
    }

    /**
     * 获取任务分类分布
     */
    public Map<String, Object> getCategoryDistribution() {
        Map<String, Object> result = new HashMap<>();

        List<Map<String, Object>> distribution = taskMapper.selectMaps(
                new QueryWrapper<Task>()
                        .select("category, COUNT(*) as count")
                        .groupBy("category"));

        // 转换为前端需要的格式
        List<Map<String, Object>> data = new ArrayList<>();
        Map<String, String> categoryNames = Map.of(
                "EXPRESS", "快递代取",
                "FOOD", "代买餐食",
                "PRINT", "打印服务",
                "SHOPPING", "代购商品",
                "ERRAND", "跑腿服务",
                "OTHER", "其他");

        for (Map<String, Object> item : distribution) {
            String category = (String) item.get("category");
            int count = ((Number) item.get("count")).intValue();
            data.add(Map.of(
                    "name", categoryNames.getOrDefault(category, category),
                    "value", count,
                    "category", category));
        }

        result.put("success", true);
        result.put("data", data);

        return result;
    }

    // ==================== 辅助方法 ====================

    private BigDecimal calculateTodayGMV() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = todayStart.plusDays(1);

        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.ge("complete_time", todayStart)
                .lt("complete_time", todayEnd)
                .eq("status", Task.STATUS_COMPLETED);

        List<Task> completedTasks = taskMapper.selectList(wrapper);

        return completedTasks.stream()
                .map(Task::getBounty)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private LocalDateTime getStartTimeByPeriod(String period) {
        if (period == null)
            return null;

        LocalDate today = LocalDate.now();
        return switch (period) {
            case "today" -> today.atStartOfDay();
            case "7d" -> today.minusDays(7).atStartOfDay();
            case "30d" -> today.minusDays(30).atStartOfDay();
            case "90d" -> today.minusDays(90).atStartOfDay();
            default -> null;
        };
    }
}
