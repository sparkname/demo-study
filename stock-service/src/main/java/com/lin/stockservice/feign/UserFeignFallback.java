package com.lin.stockservice.feign;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * 用户服务降级处理
 */
@Component
public class UserFeignFallback implements UserFeignClient {

    @Override
    public Map<String, Object> updateReputation(Long userId, Integer delta) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "用户服务暂不可用");
        return result;
    }

    @Override
    public Map<String, Object> getUserDetail(Long userId) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "用户服务暂不可用");
        return result;
    }

    @Override
    public Map<String, Object> updateBalance(Long userId, BigDecimal amount, String type) {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 500);
        result.put("msg", "用户服务暂不可用");
        return result;
    }

    @Override
    public Map<String, Object> updateCredit(Long userId, Integer score, String reason) {
        Map<String, Object> result = new HashMap<>();
        result.put("code", 500);
        result.put("msg", "用户服务暂不可用");
        return result;
    }
}
