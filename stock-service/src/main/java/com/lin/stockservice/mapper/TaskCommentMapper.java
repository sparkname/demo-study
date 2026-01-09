package com.lin.stockservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.stockservice.entity.TaskComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 任务评论 Mapper
 */
@Mapper
public interface TaskCommentMapper extends BaseMapper<TaskComment> {

    /**
     * 获取任务的所有评论（包含用户信息）
     */
    @Select("SELECT c.*, u.username, u.nickname, u.avatar " +
            "FROM task_comment c " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "WHERE c.task_id = #{taskId} AND c.status = 1 " +
            "ORDER BY c.create_time ASC")
    List<TaskComment> selectCommentsWithUserInfo(@Param("taskId") Long taskId);

    /**
     * 获取根评论列表（分页用）
     */
    @Select("SELECT c.*, u.username, u.nickname, u.avatar " +
            "FROM task_comment c " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "WHERE c.task_id = #{taskId} AND c.status = 1 AND c.parent_id IS NULL " +
            "ORDER BY c.create_time DESC " +
            "LIMIT #{offset}, #{limit}")
    List<TaskComment> selectRootComments(@Param("taskId") Long taskId,
            @Param("offset") int offset,
            @Param("limit") int limit);

    /**
     * 获取根评论总数
     */
    @Select("SELECT COUNT(*) FROM task_comment WHERE task_id = #{taskId} AND status = 1 AND parent_id IS NULL")
    int countRootComments(@Param("taskId") Long taskId);

    /**
     * 获取某个根评论下的所有子评论（按时间升序）
     */
    @Select("SELECT c.*, u.username, u.nickname, u.avatar, " +
            "(SELECT nickname FROM user WHERE id = c.reply_to_user_id) as reply_to_nickname " +
            "FROM task_comment c " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "WHERE c.root_id = #{rootId} AND c.status = 1 AND c.parent_id IS NOT NULL " +
            "ORDER BY c.create_time ASC")
    List<TaskComment> selectChildrenByRootId(@Param("rootId") Long rootId);

    /**
     * 获取任务的评论总数
     */
    @Select("SELECT COUNT(*) FROM task_comment WHERE task_id = #{taskId} AND status = 1")
    int countByTaskId(@Param("taskId") Long taskId);
}
