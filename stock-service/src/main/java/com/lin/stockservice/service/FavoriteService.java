package com.lin.stockservice.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.stockservice.entity.Task;
import com.lin.stockservice.entity.UserFavorite;
import com.lin.stockservice.mapper.TaskMapper;
import com.lin.stockservice.mapper.UserFavoriteMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 收藏服务
 */
@Service
public class FavoriteService extends ServiceImpl<UserFavoriteMapper, UserFavorite> {

    @Autowired
    private UserFavoriteMapper favoriteMapper;

    @Autowired
    private TaskMapper taskMapper;

    /**
     * 添加收藏
     */
    @Transactional
    public boolean addFavorite(Long userId, Long taskId) {
        // 检查是否已收藏
        if (isFavorited(userId, taskId)) {
            return false;
        }

        UserFavorite favorite = new UserFavorite();
        favorite.setUserId(userId);
        favorite.setTaskId(taskId);
        favoriteMapper.insert(favorite);

        System.out.println("❤️ 用户 " + userId + " 收藏了任务 " + taskId);
        return true;
    }

    /**
     * 取消收藏
     */
    @Transactional
    public boolean removeFavorite(Long userId, Long taskId) {
        QueryWrapper<UserFavorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.eq("task_id", taskId);

        int deleted = favoriteMapper.delete(wrapper);

        if (deleted > 0) {
            System.out.println("💔 用户 " + userId + " 取消收藏任务 " + taskId);
        }
        return deleted > 0;
    }

    /**
     * 切换收藏状态
     */
    @Transactional
    public boolean toggleFavorite(Long userId, Long taskId) {
        if (isFavorited(userId, taskId)) {
            return removeFavorite(userId, taskId);
        } else {
            return addFavorite(userId, taskId);
        }
    }

    /**
     * 检查是否已收藏
     */
    public boolean isFavorited(Long userId, Long taskId) {
        return favoriteMapper.checkFavorite(userId, taskId) > 0;
    }

    /**
     * 获取用户收藏列表（任务列表）
     */
    public List<Task> getMyFavorites(Long userId) {
        List<Long> taskIds = favoriteMapper.selectTaskIdsByUserId(userId);

        if (taskIds.isEmpty()) {
            return new ArrayList<>();
        }

        // 批量查询任务
        QueryWrapper<Task> wrapper = new QueryWrapper<>();
        wrapper.in("id", taskIds);
        wrapper.orderByDesc("create_time");

        return taskMapper.selectList(wrapper);
    }

    /**
     * 获取用户收藏数量
     */
    public int getFavoriteCount(Long userId) {
        QueryWrapper<UserFavorite> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        return Math.toIntExact(favoriteMapper.selectCount(wrapper));
    }

    /**
     * 删除某任务的所有收藏（任务被删除时调用）
     */
    @Transactional
    public void removeFavoritesByTaskId(Long taskId) {
        QueryWrapper<UserFavorite> wrapper = new QueryWrapper<>();
        wrapper.eq("task_id", taskId);
        favoriteMapper.delete(wrapper);
    }
}
