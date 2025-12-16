package com.lin.stockservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.stockservice.entity.Stock;
import org.apache.ibatis.annotations.Mapper;

@Mapper // ★★★ 必须加这个注解，不然报错找不到 Bean ★★★
public interface StockMapper extends BaseMapper<Stock> {
}