package com.lin.orderservice.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lin.orderservice.entity.Order;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderMapper extends BaseMapper<Order> {
}