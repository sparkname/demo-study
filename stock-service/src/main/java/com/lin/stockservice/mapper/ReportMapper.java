package com.lin.stockservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.stockservice.entity.Report;
import org.apache.ibatis.annotations.Mapper;

/**
 * 举报记录 Mapper
 */
@Mapper
public interface ReportMapper extends BaseMapper<Report> {
}
