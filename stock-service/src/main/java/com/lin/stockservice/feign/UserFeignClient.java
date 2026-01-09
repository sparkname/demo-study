package com.lin.stockservice.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 用户服务 Feign 客户端
 */
@FeignClient(name = "bounty-user", fallback = UserFeignFallback.class)
public interface UserFeignClient {

        /**
         * 更新用户信誉分
         */
        @PostMapping("/user/internal/updateReputation")
        Map<String, Object> updateReputation(@RequestParam("userId") Long userId,
                        @RequestParam("delta") Integer delta);

        /**
         * 获取用户详情（内部接口）
         */
        @GetMapping("/user/internal/getUserDetail")
        Map<String, Object> getUserDetail(@RequestParam("userId") Long userId);

        /**
         * 更新用户余额（内部接口）
         */
        @PostMapping("/user/internal/updateBalance")
        Map<String, Object> updateBalance(@RequestParam("userId") Long userId,
                        @RequestParam("amount") BigDecimal amount,
                        @RequestParam("type") String type);

        @PostMapping("/user/internal/updateCredit")
        Map<String, Object> updateCredit(@RequestParam("userId") Long userId,
                        @RequestParam("score") Integer score,
                        @RequestParam("reason") String reason);
}
