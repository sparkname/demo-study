package com.lin.stockservice.controller;

import com.lin.stockservice.entity.Task;
import com.lin.stockservice.service.GeoService;
import com.lin.stockservice.util.GeoHashUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 地理位置服务 API (LBS)
 * 提供附近任务查询等功能
 */
@RestController
@RequestMapping("/geo")
public class GeoController {

    @Autowired
    private GeoService geoService;

    /**
     * 获取附近任务列表
     * 
     * @param latitude  用户纬度
     * @param longitude 用户经度
     * @param radius    搜索半径（米），默认 2000
     * @param limit     返回数量限制，默认 20
     */
    @GetMapping("/nearby")
    public Map<String, Object> getNearbyTasks(
            @RequestParam("latitude") double latitude,
            @RequestParam("longitude") double longitude,
            @RequestParam(value = "radius", defaultValue = "2000") double radius,
            @RequestParam(value = "limit", defaultValue = "20") int limit) {

        Map<String, Object> result = new HashMap<>();

        try {
            // 参数校验
            if (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
                result.put("code", 400);
                result.put("msg", "无效的经纬度参数");
                return result;
            }

            if (radius > 50000) {
                radius = 50000; // 最大 50km
            }

            if (limit > 100) {
                limit = 100;
            }

            // 优先使用 Redis GEO 查询
            List<Task> tasks;
            try {
                tasks = geoService.getNearbyTasks(latitude, longitude, radius, limit);
            } catch (Exception e) {
                // Redis 不可用时降级到 MySQL GeoHash 查询
                tasks = geoService.getNearbyTasksByGeoHash(latitude, longitude, radius, limit);
            }

            // 转换为 VO 并包含距离信息
            List<Map<String, Object>> taskList = tasks.stream().map(task -> {
                Map<String, Object> vo = new HashMap<>();
                vo.put("id", task.getId());
                vo.put("publisherId", task.getPublisherId());
                vo.put("hunterId", task.getHunterId());
                vo.put("title", task.getTitle());
                vo.put("description", task.getDescription());
                vo.put("category", task.getCategory());
                vo.put("bounty", task.getBounty());
                vo.put("status", task.getStatus());
                vo.put("deadline", task.getDeadline());
                vo.put("location", task.getLocation());
                vo.put("imageUrl", task.getImageUrl());
                vo.put("createTime", task.getCreateTime());
                vo.put("latitude", task.getLatitude());
                vo.put("longitude", task.getLongitude());
                vo.put("distance", task.getDistance());
                vo.put("distanceText", geoService.formatDistance(task.getDistance() != null ? task.getDistance() : 0));
                return vo;
            }).collect(Collectors.toList());

            result.put("code", 200);
            result.put("msg", "success");
            result.put("data", taskList);
            result.put("total", taskList.size());
            result.put("center", Map.of("latitude", latitude, "longitude", longitude));
            result.put("radius", radius);

        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "查询失败: " + e.getMessage());
        }

        return result;
    }

    /**
     * 计算两点之间的距离
     */
    @GetMapping("/distance")
    public Map<String, Object> calculateDistance(
            @RequestParam("lat1") double lat1,
            @RequestParam("lon1") double lon1,
            @RequestParam("lat2") double lat2,
            @RequestParam("lon2") double lon2) {

        Map<String, Object> result = new HashMap<>();

        double distance = geoService.calculateDistance(lat1, lon1, lat2, lon2);

        result.put("code", 200);
        result.put("data", Map.of(
                "distance", distance,
                "distanceText", geoService.formatDistance(distance)));

        return result;
    }

    /**
     * 生成 GeoHash 编码
     */
    @GetMapping("/geohash")
    public Map<String, Object> getGeoHash(
            @RequestParam("latitude") double latitude,
            @RequestParam("longitude") double longitude,
            @RequestParam(value = "precision", defaultValue = "8") int precision) {

        Map<String, Object> result = new HashMap<>();

        String geoHash = GeoHashUtil.encode(latitude, longitude, precision);

        result.put("code", 200);
        result.put("data", Map.of(
                "geoHash", geoHash,
                "precision", precision,
                "latitude", latitude,
                "longitude", longitude));

        return result;
    }

    /**
     * 同步所有任务位置到 Redis GEO（管理接口）
     */
    @PostMapping("/sync")
    public Map<String, Object> syncTaskLocations() {
        Map<String, Object> result = new HashMap<>();

        try {
            geoService.syncAllTasksToRedisGeo();
            result.put("code", 200);
            result.put("msg", "同步成功");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("msg", "同步失败: " + e.getMessage());
        }

        return result;
    }
}
