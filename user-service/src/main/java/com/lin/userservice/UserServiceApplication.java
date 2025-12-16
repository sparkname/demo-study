package com.lin.userservice;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Bounty-User 用户服务启动类
 * 核心功能：用户注册、登录、信息管理
 */
@SpringBootApplication
@EnableDiscoveryClient
@MapperScan("com.lin.userservice.mapper")
public class UserServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(UserServiceApplication.class, args);
        System.out.println("========================================");
        System.out.println("   👤 Bounty-User 用户服务启动成功！");
        System.out.println("   端口: 8081");
        System.out.println("========================================");
    }
}
