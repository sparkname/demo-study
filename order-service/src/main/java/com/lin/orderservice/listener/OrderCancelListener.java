package com.lin.orderservice.listener;

import com.lin.orderservice.entity.Order;
import com.lin.orderservice.mapper.OrderMapper;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(topic = "order-cancel-topic", consumerGroup = "order-cancel-group")
public class OrderCancelListener implements RocketMQListener<String> {

    @Autowired
    private OrderMapper orderMapper;

    @Override
    public void onMessage(String orderId) {
        System.out.println("⚠️ [Order] 收到库存不足通知，正在取消订单: " + orderId);

        // 1. 根据 ID 找到订单
        Long id = Long.valueOf(orderId);
        Order order = orderMapper.selectById(id);

        if (order != null) {
            // 2. 修改状态为 "CANCELLED" (取消/失败)
            order.setStatus("CANCELLED"); // 或者是 "FAILED"
            orderMapper.updateById(order);
            System.out.println("✅ 订单 [" + orderId + "] 状态已修正为：CANCELLED");
        }
    }
}