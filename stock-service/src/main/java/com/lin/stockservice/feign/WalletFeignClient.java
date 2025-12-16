package com.lin.stockservice.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 钱包服务 Feign 客户端
 */
@FeignClient(name = "bounty-wallet", fallback = WalletFeignFallback.class)
public interface WalletFeignClient {

    /**
     * 冻结余额（发布任务时托管赏金）
     */
    @PostMapping("/wallet/freeze")
    Map<String, Object> freezeBalance(@RequestParam("userId") Long userId,
                                       @RequestParam("amount") BigDecimal amount,
                                       @RequestParam(value = "taskId", required = false) Long taskId);

    /**
     * 支付给猎人（任务验收通过后）
     */
    @PostMapping("/wallet/payToHunter")
    Map<String, Object> payToHunter(@RequestParam("publisherId") Long publisherId,
                                     @RequestParam("hunterId") Long hunterId,
                                     @RequestParam("amount") BigDecimal amount,
                                     @RequestParam("taskId") Long taskId);

    /**
     * 退还冻结（取消任务时）
     */
    @PostMapping("/wallet/refund")
    Map<String, Object> refundFreeze(@RequestParam("userId") Long userId,
                                      @RequestParam("amount") BigDecimal amount,
                                      @RequestParam("taskId") Long taskId);

    /**
     * 更新交易记录的任务ID
     */
    @PostMapping("/wallet/updateTransactionTaskId")
    void updateTransactionTaskId(@RequestParam("transactionId") Long transactionId,
                                  @RequestParam("taskId") Long taskId);
}
