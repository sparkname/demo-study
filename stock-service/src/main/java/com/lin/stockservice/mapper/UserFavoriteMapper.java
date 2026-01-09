package com.lin.stockservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.stockservice.entity.UserFavorite;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户收藏 Mapper
 */
@Mapper
public interface UserFavoriteMapper extends BaseMapper<UserFavorite> {

    /**
     * 检查是否已收藏
     */
    @Select("SELECT COUNT(*) FROM user_favorite WHERE user_id = #{userId} AND task_id = #{taskId}")
    int checkFavorite(@Param("userId") Long userId, @Param("taskId") Long taskId);

    /**
     * 获取用户收藏的任务ID列表
     */
    @Select("SELECT task_id FROM user_favorite WHERE user_id = #{userId} ORDER BY create_time DESC")
    List<Long> selectTaskIdsByUserId(@Param("userId") Long userId);
}
