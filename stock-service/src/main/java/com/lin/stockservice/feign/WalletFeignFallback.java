package com.lin.stockservice.feign;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * 钱包服务降级处理
 */
@Component
public class WalletFeignFallback implements WalletFeignClient {

    @Override
    public Map<String, Object> freezeBalance(Long userId, BigDecimal amount, Long taskId) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "钱包服务暂不可用");
        return result;
    }

    @Override
    public Map<String, Object> payToHunter(Long publisherId, Long hunterId, BigDecimal amount, Long taskId) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "钱包服务暂不可用");
        return result;
    }

    @Override
    public Map<String, Object> refundFreeze(Long userId, BigDecimal amount, Long taskId) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "钱包服务暂不可用");
        return result;
    }

    @Override
    public void updateTransactionTaskId(Long transactionId, Long taskId) {
        System.out.println("⚠️ 钱包服务不可用，无法更新交易记录");
    }
}
