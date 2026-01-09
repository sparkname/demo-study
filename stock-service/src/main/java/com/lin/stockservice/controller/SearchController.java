package com.lin.stockservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lin.stockservice.common.Result;
import com.lin.stockservice.dto.TaskVO;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.service.TaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 搜索控制器
 */
@RestController
@RequestMapping("/search")
public class SearchController {

    @Autowired
    private TaskService taskService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String HOT_SEARCH_KEY = "hot_search_keywords";
    private static final String SEARCH_HISTORY_PREFIX = "search_history:";

    /**
     * 搜索任务
     */
    @GetMapping("/task")
    public Result<Map<String, Object>> searchTask(
            @RequestParam("keyword") String keyword,
            @RequestParam(value = "current", defaultValue = "1") int current,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "category", required = false) String category) {
        
        // 记录搜索关键词到热搜
        recordSearchKeyword(keyword);
        
        // 记录用户搜索历史
        if (StpUtil.isLogin()) {
            Long userId = StpUtil.getLoginIdAsLong();
            recordUserSearchHistory(userId, keyword);
        }
        
        // 构建查询条件
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Task::getStatus, "WAITING")
               .and(w -> w.like(Task::getTitle, keyword)
                         .or()
                         .like(Task::getDescription, keyword));
        
        if (category != null && !category.isEmpty()) {
            wrapper.eq(Task::getCategory, category);
        }
        
        wrapper.orderByDesc(Task::getCreateTime);
        
        // 分页查询
        Page<Task> page = new Page<>(current, size);
        Page<Task> taskPage = taskService.page(page, wrapper);
        
        // 转换为VO
        List<TaskVO> voList = taskPage.getRecords().stream()
                .map(taskService::toTaskVO)
                .collect(Collectors.toList());
        
        Map<String, Object> data = new HashMap<>();
        data.put("records", voList);
        data.put("total", taskPage.getTotal());
        data.put("pages", taskPage.getPages());
        data.put("current", taskPage.getCurrent());
        
        return Result.success(data);
    }

    /**
     * 获取热门搜索
     */
    @GetMapping("/hot")
    public Result<List<String>> getHotSearch(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        
        // 从Redis获取热搜关键词（按分数降序）
        Set<Object> hotKeywords = redisTemplate.opsForZSet()
                .reverseRange(HOT_SEARCH_KEY, 0, limit - 1);
        
        List<String> result = new ArrayList<>();
        if (hotKeywords != null) {
            for (Object keyword : hotKeywords) {
                result.add(keyword.toString());
            }
        }
        
        // 如果没有热搜数据，返回默认推荐
        if (result.isEmpty()) {
            result.addAll(Arrays.asList(
                "快递代拿", "外卖代取", "文档打印", 
                "课程代购", "帮买饭", "图书馆占座",
                "快递代寄", "打水", "取件", "代买"
            ));
        }
        
        return Result.success(result);
    }

    /**
     * 获取用户搜索历史
     */
    @GetMapping("/history")
    public Result<List<String>> getSearchHistory(
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        
        if (!StpUtil.isLogin()) {
            return Result.success(new ArrayList<>());
        }
        
        Long userId = StpUtil.getLoginIdAsLong();
        String key = SEARCH_HISTORY_PREFIX + userId;
        
        List<Object> history = redisTemplate.opsForList().range(key, 0, limit - 1);
        List<String> result = new ArrayList<>();
        
        if (history != null) {
            for (Object keyword : history) {
                result.add(keyword.toString());
            }
        }
        
        return Result.success(result);
    }

    /**
     * 清除搜索历史
     */
    @DeleteMapping("/history")
    public Result<Void> clearSearchHistory() {
        if (!StpUtil.isLogin()) {
            return Result.error("未登录");
        }
        
        Long userId = StpUtil.getLoginIdAsLong();
        String key = SEARCH_HISTORY_PREFIX + userId;
        redisTemplate.delete(key);
        
        return Result.success("搜索历史已清除", null);
    }

    /**
     * 记录搜索关键词到热搜榜
     */
    private void recordSearchKeyword(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return;
        }
        
        keyword = keyword.trim();
        // 增加关键词分数
        redisTemplate.opsForZSet().incrementScore(HOT_SEARCH_KEY, keyword, 1);
        // 设置过期时间（7天）
        redisTemplate.expire(HOT_SEARCH_KEY, 7, TimeUnit.DAYS);
    }

    /**
     * 记录用户搜索历史
     */
    private void recordUserSearchHistory(Long userId, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return;
        }
        
        keyword = keyword.trim();
        String key = SEARCH_HISTORY_PREFIX + userId;
        
        // 移除重复的关键词
        redisTemplate.opsForList().remove(key, 0, keyword);
        // 添加到列表头部
        redisTemplate.opsForList().leftPush(key, keyword);
        // 保留最近20条
        redisTemplate.opsForList().trim(key, 0, 19);
        // 设置过期时间（30天）
        redisTemplate.expire(key, 30, TimeUnit.DAYS);
    }
}
