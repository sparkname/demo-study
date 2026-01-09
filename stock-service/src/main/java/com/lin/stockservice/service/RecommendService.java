package com.lin.stockservice.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.entity.UserTaskBehavior;
import com.lin.stockservice.mapper.TaskMapper;
import com.lin.stockservice.mapper.UserTaskBehaviorMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 任务推荐服务
 * 实现基于用户行为的个性化推荐
 * 
 * 推荐策略：
 * 1. 内容推荐（Content-Based）：根据用户历史偏好的分类推荐
 * 2. 协同过滤（Collaborative Filtering）：根据相似用户的行为推荐
 * 3. 热门推荐：新用户或无历史数据时的兜底策略
 */
@Service
public class RecommendService {

    private static final String RECOMMEND_CACHE_KEY = "recommend:user:";
    private static final int CACHE_EXPIRE_MINUTES = 30;

    @Autowired
    private UserTaskBehaviorMapper behaviorMapper;

    @Autowired
    private TaskMapper taskMapper;

    @Autowired
    private StringRedisTemplate redisTemplate;

    /**
     * 记录用户行为
     * 
     * @param userId       用户ID
     * @param taskId       任务ID
     * @param behaviorType 行为类型
     * @param category     任务分类（可选）
     */
    public void recordBehavior(Long userId, Long taskId, String behaviorType, String category) {
        if (userId == null || taskId == null || behaviorType == null) {
            return;
        }

        try {
            UserTaskBehavior behavior = new UserTaskBehavior();
            behavior.setUserId(userId);
            behavior.setTaskId(taskId);
            behavior.setBehaviorType(behaviorType);
            behavior.setCategory(category);
            behaviorMapper.insert(behavior);

            // 清除该用户的推荐缓存
            redisTemplate.delete(RECOMMEND_CACHE_KEY + userId);

            System.out.println("📊 记录用户行为: userId=" + userId + ", taskId=" + taskId +
                    ", type=" + behaviorType + ", category=" + category);
        } catch (Exception e) {
            System.err.println("记录用户行为失败: " + e.getMessage());
        }
    }

    /**
     * 获取个性化推荐任务
     * 
     * @param userId 用户ID
     * @param limit  推荐数量
     * @return 推荐的任务列表
     */
    public List<Task> getRecommendedTasks(Long userId, int limit) {
        List<Task> recommendations = new ArrayList<>();

        if (userId == null) {
            // 未登录用户返回热门任务
            return getHotTasks(limit);
        }

        try {
            // 1. 尝试从缓存获取
            String cacheKey = RECOMMEND_CACHE_KEY + userId;
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null && !cached.isEmpty()) {
                List<Long> taskIds = Arrays.stream(cached.split(","))
                        .map(Long::parseLong)
                        .collect(Collectors.toList());
                if (!taskIds.isEmpty()) {
                    return getTasksByIds(taskIds, limit);
                }
            }

            // 2. 获取用户分类偏好
            List<Map<String, Object>> preferences = behaviorMapper.getUserCategoryPreferences(userId);

            if (preferences.isEmpty()) {
                // 无历史行为，返回热门任务
                return getHotTasks(limit);
            }

            // 3. 基于分类偏好推荐（内容推荐）
            List<String> preferredCategories = preferences.stream()
                    .limit(3) // 取前3个偏好分类
                    .map(p -> (String) p.get("category"))
                    .filter(Objects::nonNull)
                    .collect(Collectors.toList());

            List<Long> recentInteracted = behaviorMapper.getRecentInteractedTaskIds(userId, 50);

            // 查询偏好分类的待抢任务
            QueryWrapper<Task> wrapper = new QueryWrapper<>();
            wrapper.eq("status", Task.STATUS_WAITING);
            if (!preferredCategories.isEmpty()) {
                wrapper.in("category", preferredCategories);
            }
            if (!recentInteracted.isEmpty()) {
                wrapper.notIn("id", recentInteracted); // 排除已交互的
            }
            wrapper.orderByDesc("create_time");
            wrapper.last("LIMIT " + (limit * 2)); // 多查一些用于混合

            List<Task> contentBasedTasks = taskMapper.selectList(wrapper);
            recommendations.addAll(contentBasedTasks);

            // 4. 补充协同过滤推荐
            if (recommendations.size() < limit) {
                List<Task> cfTasks = getCollaborativeFilteringTasks(userId, limit - recommendations.size(),
                        recentInteracted);
                recommendations.addAll(cfTasks);
            }

            // 5. 如果还不够，补充热门任务
            if (recommendations.size() < limit) {
                List<Task> hotTasks = getHotTasks(limit - recommendations.size());
                for (Task hot : hotTasks) {
                    if (recommendations.stream().noneMatch(t -> t.getId().equals(hot.getId()))) {
                        recommendations.add(hot);
                    }
                }
            }

            // 6. 去重并限制数量
            recommendations = recommendations.stream()
                    .distinct()
                    .limit(limit)
                    .collect(Collectors.toList());

            // 7. 缓存结果
            if (!recommendations.isEmpty()) {
                String taskIds = recommendations.stream()
                        .map(t -> t.getId().toString())
                        .collect(Collectors.joining(","));
                redisTemplate.opsForValue().set(cacheKey, taskIds, CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES);
            }

        } catch (Exception e) {
            System.err.println("获取推荐失败: " + e.getMessage());
            return getHotTasks(limit);
        }

        return recommendations;
    }

    /**
     * 协同过滤推荐
     */
    private List<Task> getCollaborativeFilteringTasks(Long userId, int limit, List<Long> excludeTaskIds) {
        try {
            // 找相似用户
            List<Long> similarUsers = behaviorMapper.getSimilarUsers(userId);
            if (similarUsers.isEmpty()) {
                return Collections.emptyList();
            }

            // 获取相似用户喜欢的任务
            String similarUserIds = similarUsers.stream()
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));

            List<Long> recommendedIds = behaviorMapper.getCollaborativeRecommendedTaskIds(
                    userId, similarUserIds, limit * 2);

            if (recommendedIds.isEmpty()) {
                return Collections.emptyList();
            }

            // 查询任务详情（只要待抢状态）
            QueryWrapper<Task> wrapper = new QueryWrapper<>();
            wrapper.in("id", recommendedIds);
            wrapper.eq("status", Task.STATUS_WAITING);
            if (!excludeTaskIds.isEmpty()) {
                wrapper.notIn("id", excludeTaskIds);
            }
            wrapper.last("LIMIT " + limit);

            return taskMapper.selectList(wrapper);
        } catch (Exception e) {
            System.err.println("协同过滤推荐失败: " + e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * 获取热门任务（兜底策略）
     */
    public List<Task> getHotTasks(int limit) {
        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.eq("status", Task.STATUS_WAITING);
        wrapper.orderByDesc("bounty"); // 按赏金排序
        wrapper.orderByDesc("create_time");
        wrapper.last("LIMIT " + limit);
        return taskMapper.selectList(wrapper);
    }

    /**
     * 根据ID列表获取任务（保持顺序）
     */
    private List<Task> getTasksByIds(List<Long> taskIds, int limit) {
        if (taskIds.isEmpty()) {
            return Collections.emptyList();
        }

        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.in("id", taskIds);
        wrapper.eq("status", Task.STATUS_WAITING);

        List<Task> tasks = taskMapper.selectList(wrapper);

        // 保持原有顺序
        Map<Long, Task> taskMap = tasks.stream()
                .collect(Collectors.toMap(Task::getId, t -> t));

        return taskIds.stream()
                .filter(taskMap::containsKey)
                .map(taskMap::get)
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * 获取用户的分类偏好
     */
    public List<Map<String, Object>> getUserPreferences(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        return behaviorMapper.getUserCategoryPreferences(userId);
    }

    /**
     * 清除用户推荐缓存
     */
    public void clearUserCache(Long userId) {
        redisTemplate.delete(RECOMMEND_CACHE_KEY + userId);
    }
}
