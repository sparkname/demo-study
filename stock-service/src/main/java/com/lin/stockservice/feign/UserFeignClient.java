package com.lin.stockservice.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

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
}
