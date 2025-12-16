package com.lin.stockservice.config;

import org.springframework.context.annotation.Configuration;

/**
 * Sa-Token 配置
 * 用于从 HTTP Header 中读取 Token 验证用户身份
 */
@Configuration
public class SaTokenConfig {
    // 使用默认配置，Sa-Token 会自动从 Header 中读取 token
    // token-name 在 application.yml 中配置为 "satoken"
}
