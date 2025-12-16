package com.lin.stockservice.listener;

import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(topic = "order-create-topic", consumerGroup = "stock-group")
//order-create-topic意思是监听订单创建的主题，为什么要用主题呢？因为在分布式系统中，主题（Topic）是一种发布/订阅模式的消息传递机制，它允许消息生产者将消息发送到一个主题，而多个消费者可以订阅这个主题来接收消息。这种机制有几个重要的好处：
//解耦合：生产者和消费者之间不需要直接通信，生产者只需将消息发送到主题，消费者则从主题中接收消息。这种解耦合使得系统更加灵活和可扩展。
//多消费者支持：多个消费者可以订阅同一个主题，从而实现消息的广播和分发。这对于需要多个服务处理同一类消息的场景非常有用。
//异步处理：主题机制支持异步消息传递，生产者发送消息后不需要等待消费者处理完成，从而提高系统的响应速度和吞吐量。
//扩展性：随着系统的发展，可以方便地添加新的消费者来处理主题中的消息，而不需要修改现有的生产者代码。
//举个例子来说，假设有一个电商平台，当用户下单时，订单服务会将订单创建的消息发送到 "order-create-topic" 主题。库存服务订阅了这个主题，当有新的订单创建消息时，库存服务会收到通知并相应地扣减库存。这种方式使得订单服务和库存服务之间实现了松耦合，彼此独立发展，同时也能高效地处理订单创建和库存更新的流程。
//松耦合是什么意思？松耦合（Loose Coupling）是一种设计原则，指的是系统中的各个组件或模块之间的依赖关系尽可能地减少，使得它们能够独立地变化和演进。松耦合的好处包括提高系统的灵活性、可维护性和可扩展性。通过使用消息队列和主题机制，可以实现组件之间的松耦合，因为组件之间不需要直接通信，而是通过消息传递来进行交互。

//为什么需要定义consumerGroup？在消息队列系统中，定义 consumerGroup（消费者组）有几个重要的原因和作用：
//负载均衡：当多个消费者实例属于同一个消费者组时，消息队列会将消息均匀地分配给这些消费者实例，从而实现负载均衡。这有助于提高系统的处理能力和吞吐量。
//消息重复消费控制：消费者组可以帮助控制消息的重复消费。对于同一个消费者组内的多个消费者实例，消息队列通常会确保每条消息只被其中一个实例消费一次，避免了重复处理的问题。
//扩展性：通过定义消费者组，可以方便地添加或移除消费者实例，而不需要修改生产者的代码。这使得系统能够根据负载情况动态调整消费者的数量，提高了系统的弹性。
//隔离不同业务逻辑：不同的消费者组可以处理不同类型的消息或业务逻辑。通过将消费者划分到不同的组，可以实现对消息处理的隔离，避免相互干扰。
//容错性：如果某个消费者实例出现故障，其他实例仍然可以继续处理消息，从而提高了系统的容错能力和可靠性。
public class StockListener implements RocketMQListener<String> {

    @Override
    public void onMessage(String msg) {
        // msg 就是刚才发过来的 "1001"
        System.out.println("📦 库存服务收到消息，准备扣减库存，商品ID: " + msg);

        // TODO: 这里调用你之前的 deduct() 方法去数据库扣减库存
        // stockService.deduct(msg, 1);

        // 模拟耗时操作 (证明是异步的)
        try { Thread.sleep(2000); } catch (InterruptedException e) {}
        System.out.println("✅ 库存扣减完成！");
    }
}