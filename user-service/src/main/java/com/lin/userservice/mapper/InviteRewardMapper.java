package com.lin.userservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.userservice.entity.InviteReward;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 邀请奖励 Mapper
 */
@Mapper
public interface InviteRewardMapper extends BaseMapper<InviteReward> {

    /**
     * 获取用户邀请记录列表
     */
    @Select("SELECT * FROM invite_reward WHERE inviter_id = #{inviterId} ORDER BY create_time DESC")
    List<InviteReward> selectByInviterId(@Param("inviterId") Long inviterId);

    /**
     * 统计用户已邀请人数
     */
    @Select("SELECT COUNT(*) FROM invite_reward WHERE inviter_id = #{inviterId}")
    int countByInviterId(@Param("inviterId") Long inviterId);

    /**
     * 统计用户已发放奖励数
     */
    @Select("SELECT COUNT(*) FROM invite_reward WHERE inviter_id = #{inviterId} AND status = 1")
    int countIssuedByInviterId(@Param("inviterId") Long inviterId);
}
