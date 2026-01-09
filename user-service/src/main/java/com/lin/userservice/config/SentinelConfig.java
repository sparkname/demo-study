package com.lin.userservice.config;

import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import jakarta.annotation.PostConstruct;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * Sentinel 限流配置
 * 
 * 配置用户服务关键接口的限流规则：
 * 1. 登录接口 - 防止暴力破解
 * 2. 注册接口 - 防止恶意注册
 */
@Configuration
public class SentinelConfig {

    @PostConstruct
    public void initFlowRules() {
        List<FlowRule> rules = new ArrayList<>();

        // 登录接口限流：每秒最多 100 个请求
        FlowRule loginRule = new FlowRule();
        loginRule.setResource("userLogin");
        loginRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        loginRule.setCount(100);
        loginRule.setLimitApp("default");
        rules.add(loginRule);

        // 注册接口限流：每秒最多 50 个请求
        FlowRule registerRule = new FlowRule();
        registerRule.setResource("userRegister");
        registerRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        registerRule.setCount(50);
        registerRule.setLimitApp("default");
        rules.add(registerRule);

        FlowRuleManager.loadRules(rules);
        
        System.out.println("✅ Sentinel 限流规则已加载（用户服务）");
    }
}
