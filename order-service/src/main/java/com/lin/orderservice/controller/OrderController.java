package com.lin.orderservice.controller;

import com.lin.orderservice.entity.Order;
import com.lin.orderservice.mapper.OrderMapper;
import io.seata.spring.annotation.GlobalTransactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import cn.dev33.satoken.stp.StpUtil;
import org.apache.rocketmq.spring.core.RocketMQTemplate;

@RestController
@RequestMapping("/order")
public class OrderController {

    @Autowired
    private RocketMQTemplate rocketmqTemplate; // 注入 MQ 工具类

    @Autowired
    private OrderMapper orderMapper;

    @RequestMapping("/create")
    public String create() {
        // 1. 先把订单入库（状态设为“处理中”）
        Order order = new Order();
        order.setUserId(String.valueOf(StpUtil.getLoginIdAsLong()));
        order.setCommodityCode("1001");
        order.setCount(1);
        order.setMoney(100);
        order.setStatus("PROCESSING"); // 假设你给数据库加了个 status 字段，没加也无所谓
        orderMapper.insert(order);

        // 2. ★★★ 发送消息给 MQ，让库存服务去慢慢扣 ★★★
        // 参数1: Topic (主题)，相当于“频道”
        // 参数2: 消息内容 (这里简单发个商品ID，实际应该发个 JSON 对象包含订单号等)
        String msg = order.getId() + ":" + order.getCommodityCode();
        rocketmqTemplate.convertAndSend("order-create-topic", msg);

        System.out.println("订单已创建，消息已发送，等待库存扣减...");

        // 3. 直接返回给用户，不需要等库存扣完
        return "订单提交成功！正在后台处理中...(ID:" + order.getId() + ")";
    }
}
