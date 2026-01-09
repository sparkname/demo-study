package com.lin.stockservice.config;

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
 * 配置核心接口的限流规则：
 * 1. 抢单接口 - 高并发场景，需要限流保护
 * 2. 其他关键接口的限流配置
 */
@Configuration
public class SentinelConfig {

    @PostConstruct
    public void initFlowRules() {
        List<FlowRule> rules = new ArrayList<>();

        // 抢单接口限流：每秒最多 200 个请求（QPS 限流）
        FlowRule grabTaskRule = new FlowRule();
        grabTaskRule.setResource("grabTask");
        grabTaskRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        grabTaskRule.setCount(200);
        grabTaskRule.setLimitApp("default");
        grabTaskRule.setControlBehavior(RuleConstant.CONTROL_BEHAVIOR_WARM_UP); // 预热模式
        grabTaskRule.setWarmUpPeriodSec(10); // 10秒预热时间
        rules.add(grabTaskRule);

        // 发布任务接口限流：每秒最多 50 个请求
        FlowRule publishTaskRule = new FlowRule();
        publishTaskRule.setResource("publishTask");
        publishTaskRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        publishTaskRule.setCount(50);
        publishTaskRule.setLimitApp("default");
        rules.add(publishTaskRule);

        // 提交任务接口限流：每秒最多 100 个请求
        FlowRule submitTaskRule = new FlowRule();
        submitTaskRule.setResource("submitTask");
        submitTaskRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        submitTaskRule.setCount(100);
        submitTaskRule.setLimitApp("default");
        rules.add(submitTaskRule);

        FlowRuleManager.loadRules(rules);
        
        System.out.println("✅ Sentinel 限流规则已加载");
    }
}
