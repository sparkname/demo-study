package com.lin.stockservice;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Bounty-Task 任务服务启动类
 * 核心功能：任务发布、抢单、验收
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.lin.stockservice.feign")
@MapperScan("com.lin.stockservice.mapper")
@EnableScheduling
public class StockServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(StockServiceApplication.class, args);
        System.out.println("========================================");
        System.out.println("   🎯 Bounty-Task 任务服务启动成功！");
        System.out.println("   端口: 8082");
        System.out.println("========================================");
    }
}