package com.lin.stockservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient; // 导入这个
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
 // 重点：开启服务发现功能
public class StockServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(StockServiceApplication.class, args);
    }
}