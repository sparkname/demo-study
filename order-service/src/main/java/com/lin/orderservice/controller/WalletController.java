package com.lin.orderservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.lin.orderservice.entity.WalletTransaction;
import com.lin.orderservice.service.WalletService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bounty-Wallet 钱包控制器
 * 提供余额管理、交易记录等功能
 */
@RestController
@RequestMapping("/wallet")
public class WalletController {

    @Autowired
    private WalletService walletService;

    /**
     * 冻结余额（发布任务时托管赏金）- 供 Task 服务 Feign 调用
     */
    @PostMapping("/freeze")
    public Map<String, Object> freezeBalance(@RequestParam("userId") Long userId,
                                              @RequestParam("amount") BigDecimal amount,
                                              @RequestParam(value = "taskId", required = false) Long taskId) {
        return walletService.freezeBalance(userId, amount, taskId);
    }

    /**
     * 支付给猎人 - 供 Task 服务 Feign 调用
     */
    @PostMapping("/payToHunter")
    public Map<String, Object> payToHunter(@RequestParam("publisherId") Long publisherId,
                                            @RequestParam("hunterId") Long hunterId,
                                            @RequestParam("amount") BigDecimal amount,
                                            @RequestParam("taskId") Long taskId) {
        return walletService.payToHunter(publisherId, hunterId, amount, taskId);
    }

    /**
     * 退还冻结（取消任务时）- 供 Task 服务 Feign 调用
     */
    @PostMapping("/refund")
    public Map<String, Object> refundFreeze(@RequestParam("userId") Long userId,
                                             @RequestParam("amount") BigDecimal amount,
                                             @RequestParam("taskId") Long taskId) {
        return walletService.refundFreeze(userId, amount, taskId);
    }

    /**
     * 更新交易记录的任务ID - 供 Task 服务 Feign 调用
     */
    @PostMapping("/updateTransactionTaskId")
    public void updateTransactionTaskId(@RequestParam("transactionId") Long transactionId,
                                         @RequestParam("taskId") Long taskId) {
        walletService.updateTransactionTaskId(transactionId, taskId);
    }

    /**
     * 充值（模拟）
     */
    @PostMapping("/recharge")
    public Map<String, Object> recharge(@RequestParam("amount") BigDecimal amount) {
        Long userId = StpUtil.getLoginIdAsLong();
        return walletService.recharge(userId, amount);
    }

    /**
     * 获取我的交易记录
     */
    @GetMapping("/transactions")
    public Map<String, Object> getMyTransactions() {
        Map<String, Object> result = new HashMap<>();
        Long userId = StpUtil.getLoginIdAsLong();
        List<WalletTransaction> transactions = walletService.getUserTransactions(userId);
        result.put("success", true);
        result.put("data", transactions);
        return result;
    }

    /**
     * 测试分布式事务回滚
     * 模拟钱包服务异常，触发 Seata 回滚
     */
    @PostMapping("/test/rollback")
    public Map<String, Object> testRollback() {
        throw new RuntimeException("💥 模拟钱包服务异常，触发分布式事务回滚！");
    }
}
