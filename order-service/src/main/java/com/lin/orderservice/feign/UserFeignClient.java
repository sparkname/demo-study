package com.lin.orderservice.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 用户服务 Feign 客户端（供钱包服务调用）
 */
@FeignClient(name = "bounty-user")
public interface UserFeignClient {

    /**
     * 更新用户余额
     */
    @PostMapping("/user/internal/updateBalance")
    Map<String, Object> updateBalance(@RequestParam("userId") Long userId,
                                       @RequestParam("amount") BigDecimal amount,
                                       @RequestParam("type") String type);
}
