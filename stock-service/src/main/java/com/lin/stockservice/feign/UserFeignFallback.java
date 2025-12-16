package com.lin.stockservice.feign;

import org.springframework.stereotype.Component;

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
}
