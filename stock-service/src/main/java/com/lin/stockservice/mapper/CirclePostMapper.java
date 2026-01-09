package com.lin.stockservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.stockservice.entity.CirclePost;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 社区帖子 Mapper
 */
@Mapper
public interface CirclePostMapper extends BaseMapper<CirclePost> {

    /**
     * 增加浏览量
     */
    @Update("UPDATE circle_post SET view_count = view_count + 1 WHERE id = #{postId}")
    int incrementViewCount(@Param("postId") Long postId);

    /**
     * 增加点赞数
     */
    @Update("UPDATE circle_post SET like_count = like_count + 1 WHERE id = #{postId}")
    int incrementLikeCount(@Param("postId") Long postId);

    /**
     * 减少点赞数
     */
    @Update("UPDATE circle_post SET like_count = like_count - 1 WHERE id = #{postId} AND like_count > 0")
    int decrementLikeCount(@Param("postId") Long postId);

    /**
     * 增加评论数
     */
    @Update("UPDATE circle_post SET comment_count = comment_count + 1 WHERE id = #{postId}")
    int incrementCommentCount(@Param("postId") Long postId);

    /**
     * 获取帖子统计数据
     */
    @Select("SELECT type, COUNT(*) as count FROM circle_post WHERE status = 0 GROUP BY type")
    List<Map<String, Object>> getPostStats();
}
