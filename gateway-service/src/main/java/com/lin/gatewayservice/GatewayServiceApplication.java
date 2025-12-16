package com.lin.gatewayservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Bounty-Gateway 网关服务启动类
 * 统一入口，路由分发，Token 校验
 */
@SpringBootApplication
@EnableDiscoveryClient
public class GatewayServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayServiceApplication.class, args);
        System.out.println("========================================");
        System.out.println("   🚀 Bounty-Gateway 网关服务启动成功！");
        System.out.println("   端口: 8080");
        System.out.println("   ");
        System.out.println("   路由配置:");
        System.out.println("   /user/**  -> bounty-user:8081");
        System.out.println("   /task/**  -> bounty-task:8082");
        System.out.println("   /wallet/** -> bounty-wallet:8083");
        System.out.println("========================================");
    }
}
