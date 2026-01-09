package com.lin.stockservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.stockservice.entity.TaskStatusLog;
import org.apache.ibatis.annotations.Mapper;

/**
 * 任务状态日志 Mapper
 */
@Mapper
public interface TaskStatusLogMapper extends BaseMapper<TaskStatusLog> {
}
