package com.lin.stockservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.stockservice.entity.UserTaskBehavior;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 用户任务行为 Mapper
 */
@Mapper
public interface UserTaskBehaviorMapper extends BaseMapper<UserTaskBehavior> {

    /**
     * 获取用户的分类偏好统计（按行为权重）
     * GRAB 权重 5，COMPLETE 权重 8，FAVORITE 权重 3，VIEW 权重 1
     */
    @Select("SELECT category, " +
            "SUM(CASE " +
            "    WHEN behavior_type = 'COMPLETE' THEN 8 " +
            "    WHEN behavior_type = 'GRAB' THEN 5 " +
            "    WHEN behavior_type = 'FAVORITE' THEN 3 " +
            "    WHEN behavior_type = 'VIEW' THEN 1 " +
            "    ELSE 1 END) as score " +
            "FROM user_task_behavior " +
            "WHERE user_id = #{userId} AND category IS NOT NULL " +
            "GROUP BY category " +
            "ORDER BY score DESC")
    List<Map<String, Object>> getUserCategoryPreferences(@Param("userId") Long userId);

    /**
     * 获取与当前用户行为相似的用户（协同过滤基础）
     * 找出和当前用户有相同抢单/完成行为的其他用户
     */
    @Select("SELECT DISTINCT b2.user_id " +
            "FROM user_task_behavior b1 " +
            "JOIN user_task_behavior b2 ON b1.task_id = b2.task_id " +
            "WHERE b1.user_id = #{userId} " +
            "AND b2.user_id != #{userId} " +
            "AND b1.behavior_type IN ('GRAB', 'COMPLETE') " +
            "AND b2.behavior_type IN ('GRAB', 'COMPLETE') " +
            "LIMIT 100")
    List<Long> getSimilarUsers(@Param("userId") Long userId);

    /**
     * 获取相似用户喜欢但当前用户未交互的任务
     */
    @Select("SELECT DISTINCT b.task_id " +
            "FROM user_task_behavior b " +
            "WHERE b.user_id IN (${similarUserIds}) " +
            "AND b.behavior_type IN ('GRAB', 'COMPLETE', 'FAVORITE') " +
            "AND b.task_id NOT IN (" +
            "    SELECT task_id FROM user_task_behavior WHERE user_id = #{userId}" +
            ") " +
            "ORDER BY b.create_time DESC " +
            "LIMIT #{limit}")
    List<Long> getCollaborativeRecommendedTaskIds(
            @Param("userId") Long userId,
            @Param("similarUserIds") String similarUserIds,
            @Param("limit") int limit);

    /**
     * 获取用户最近交互过的任务ID（用于排除）
     */
    @Select("SELECT DISTINCT task_id FROM user_task_behavior " +
            "WHERE user_id = #{userId} " +
            "ORDER BY create_time DESC " +
            "LIMIT #{limit}")
    List<Long> getRecentInteractedTaskIds(@Param("userId") Long userId, @Param("limit") int limit);
}
