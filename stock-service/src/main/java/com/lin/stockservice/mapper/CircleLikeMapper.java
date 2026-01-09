package com.lin.stockservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.stockservice.entity.CircleLike;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 社区点赞 Mapper
 */
@Mapper
public interface CircleLikeMapper extends BaseMapper<CircleLike> {

    /**
     * 检查用户是否已点赞
     */
    @Select("SELECT COUNT(*) FROM circle_like WHERE post_id = #{postId} AND user_id = #{userId}")
    int checkLiked(@Param("postId") Long postId, @Param("userId") Long userId);
}
