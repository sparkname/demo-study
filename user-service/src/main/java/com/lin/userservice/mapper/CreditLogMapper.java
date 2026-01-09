package com.lin.userservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.userservice.entity.CreditLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 信用分日志 Mapper
 */
@Mapper
public interface CreditLogMapper extends BaseMapper<CreditLog> {

    /**
     * 获取用户信用分变更记录
     */
    @Select("SELECT * FROM credit_log WHERE user_id = #{userId} ORDER BY create_time DESC LIMIT #{limit}")
    List<CreditLog> selectByUserId(@Param("userId") Long userId, @Param("limit") int limit);
}
