package com.lin.stockservice.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.mapper.TaskMapper;
import com.lin.stockservice.util.GeoHashUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.GeoOperations;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 地理位置服务 (LBS)
 * 提供任务的地理位置相关功能：
 * 1. 任务位置保存到 Redis GEO
 * 2. 附近任务查询（按距离排序）
 * 3. 距离计算
 */
@Service
public class GeoService {

    private static final String GEO_KEY = "task:geo";

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private TaskMapper taskMapper;

    /**
     * 添加任务位置到 Redis GEO
     * 
     * @param taskId    任务ID
     * @param latitude  纬度
     * @param longitude 经度
     */
    public void addTaskLocation(Long taskId, double latitude, double longitude) {
        GeoOperations<String, String> geoOps = redisTemplate.opsForGeo();
        geoOps.add(GEO_KEY, new Point(longitude, latitude), String.valueOf(taskId));
    }

    /**
     * 从 Redis GEO 移除任务位置
     */
    public void removeTaskLocation(Long taskId) {
        redisTemplate.opsForGeo().remove(GEO_KEY, String.valueOf(taskId));
    }

    /**
     * 查询附近的任务（按距离排序）
     * 
     * @param latitude     用户纬度
     * @param longitude    用户经度
     * @param radiusMeters 搜索半径（米）
     * @param limit        最大返回数量
     * @return 任务列表（包含距离信息）
     */
    public List<Task> getNearbyTasks(double latitude, double longitude, double radiusMeters, int limit) {
        GeoOperations<String, String> geoOps = redisTemplate.opsForGeo();

        // 使用 Redis GEORADIUS 命令查询
        // Note: Spring Data Geo uses KILOMETERS, so convert meters to km
        Circle circle = new Circle(new Point(longitude, latitude),
                new Distance(radiusMeters / 1000.0, Metrics.KILOMETERS));

        RedisGeoCommands.GeoRadiusCommandArgs args = RedisGeoCommands.GeoRadiusCommandArgs
                .newGeoRadiusArgs()
                .includeDistance()
                .sortAscending()
                .limit(limit);

        GeoResults<RedisGeoCommands.GeoLocation<String>> results = geoOps.radius(GEO_KEY, circle, args);

        if (results == null || results.getContent().isEmpty()) {
            return Collections.emptyList();
        }

        // 提取任务 ID 和距离
        Map<Long, Double> taskDistanceMap = new LinkedHashMap<>();
        for (GeoResult<RedisGeoCommands.GeoLocation<String>> result : results) {
            Long taskId = Long.parseLong(result.getContent().getName());
            Double distance = result.getDistance().getValue();
            taskDistanceMap.put(taskId, distance);
        }

        if (taskDistanceMap.isEmpty()) {
            return Collections.emptyList();
        }

        // 批量查询任务详情
        List<Task> tasks = taskMapper.selectBatchIds(taskDistanceMap.keySet());

        // 过滤：只返回待抢状态的任务
        tasks = tasks.stream()
                .filter(t -> t.getStatus() == Task.STATUS_WAITING)
                .collect(Collectors.toList());

        // 设置距离并按距离排序
        for (Task task : tasks) {
            Double distance = taskDistanceMap.get(task.getId());
            task.setDistance(distance);
        }

        tasks.sort(Comparator.comparing(Task::getDistance, Comparator.nullsLast(Comparator.naturalOrder())));

        return tasks;
    }

    /**
     * 使用 GeoHash 前缀查询附近任务（MySQL 查询方式，不依赖 Redis GEO）
     * 适用于 Redis 不可用或需要持久化查询的场景
     */
    public List<Task> getNearbyTasksByGeoHash(double latitude, double longitude, double radiusMeters, int limit) {
        // 根据半径确定 GeoHash 精度
        int precision = GeoHashUtil.getPrecisionForRadius(radiusMeters);
        String geoHash = GeoHashUtil.encode(latitude, longitude, precision);

        // 查询匹配 GeoHash 前缀的任务
        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.likeRight("geo_hash", geoHash.substring(0, Math.max(precision - 1, 1)))
                .eq("status", Task.STATUS_WAITING)
                .isNotNull("latitude")
                .isNotNull("longitude")
                .last("LIMIT " + (limit * 2)); // 多查一些以便后续过滤

        List<Task> tasks = taskMapper.selectList(wrapper);

        // 计算实际距离并过滤
        for (Task task : tasks) {
            if (task.getLatitude() != null && task.getLongitude() != null) {
                double distance = GeoHashUtil.calculateDistance(
                        latitude, longitude,
                        task.getLatitude().doubleValue(),
                        task.getLongitude().doubleValue());
                task.setDistance(distance);
            }
        }

        // 过滤超出半径的任务，并按距离排序
        return tasks.stream()
                .filter(t -> t.getDistance() != null && t.getDistance() <= radiusMeters)
                .sorted(Comparator.comparing(Task::getDistance))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * 计算两点间的距离
     */
    public double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        return GeoHashUtil.calculateDistance(lat1, lon1, lat2, lon2);
    }

    /**
     * 同步所有有坐标的任务到 Redis GEO
     */
    public void syncAllTasksToRedisGeo() {
        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.eq("status", Task.STATUS_WAITING)
                .isNotNull("latitude")
                .isNotNull("longitude");

        List<Task> tasks = taskMapper.selectList(wrapper);

        for (Task task : tasks) {
            if (task.getLatitude() != null && task.getLongitude() != null) {
                addTaskLocation(task.getId(),
                        task.getLatitude().doubleValue(),
                        task.getLongitude().doubleValue());
            }
        }
    }

    /**
     * 生成 GeoHash 编码
     */
    public String generateGeoHash(double latitude, double longitude) {
        return GeoHashUtil.encode(latitude, longitude);
    }

    /**
     * 格式化距离为可读字符串
     */
    public String formatDistance(double distanceMeters) {
        return GeoHashUtil.formatDistance(distanceMeters);
    }
}
