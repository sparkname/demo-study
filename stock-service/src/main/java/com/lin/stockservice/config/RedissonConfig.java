package com.lin.stockservice.config;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RedissonConfig {

    @Bean
    public RedissonClient redissonClient() {
        Config config = new Config();
        // ★★★ 这里配置你的 Redis 地址 ★★★
        // useSingleServer() 表示单机模式
        // setAddress 必须以 "redis://" 开头
        config.useSingleServer()
                .setAddress("redis://127.0.0.1:6379")
                .setDatabase(0);

        // 如果你的 Redis 有密码，加上这一行：
        // .setPassword("123456");

        return Redisson.create(config);
    }
}