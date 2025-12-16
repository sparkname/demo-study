package com.lin.orderservice;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Bounty-Wallet 钱包服务启动类
 * 核心功能：余额管理、资金托管、交易记录
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.lin.orderservice.feign")
@MapperScan("com.lin.orderservice.mapper")
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
        System.out.println("========================================");
        System.out.println("   💰 Bounty-Wallet 钱包服务启动成功！");
        System.out.println("   端口: 8083");
        System.out.println("========================================");
    }
}
