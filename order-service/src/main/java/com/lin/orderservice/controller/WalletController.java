package com.lin.orderservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.lin.orderservice.common.Result;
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
     * 充值（模拟）- 支持多种调用方式
     * 
     * 方式1: POST /wallet/recharge?amount=100 (需要登录状态)
     * 方式2: POST /wallet/recharge (JSON body: {amount: 100}) (需要登录状态)
     * 方式3: POST /wallet/recharge (JSON body: {amount: 100, userId: 123}) (内部调用)
     */
    @PostMapping("/recharge")
    public Map<String, Object> recharge(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestParam(value = "amount", required = false) BigDecimal amountParam,
            @RequestHeader(value = "X-User-Id", required = false) Long headerUserId) {

        Map<String, Object> result = new HashMap<>();

        // 解析金额：优先用 body，其次用 param
        BigDecimal amount = null;
        if (body != null && body.get("amount") != null) {
            amount = new BigDecimal(body.get("amount").toString());
        } else if (amountParam != null) {
            amount = amountParam;
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            result.put("success", false);
            result.put("message", "充值金额必须大于0");
            return result;
        }

        // 解析用户ID：优先用 body，其次用 header，最后用登录状态
        Long userId = null;
        if (body != null && body.get("userId") != null) {
            userId = Long.valueOf(body.get("userId").toString());
        } else if (headerUserId != null) {
            userId = headerUserId;
        } else if (StpUtil.isLogin()) {
            userId = StpUtil.getLoginIdAsLong();
        }

        if (userId == null) {
            result.put("success", false);
            result.put("message", "未登录或未提供用户ID");
            return result;
        }

        return walletService.recharge(userId, amount);
    }

    /**
     * 获取钱包信息
     */
    @GetMapping("/info")
    public Result<Map<String, Object>> getWalletInfo() {
        Long userId = StpUtil.getLoginIdAsLong();

        Map<String, Object> walletInfo = new HashMap<>();

        // 从用户服务获取余额信息（通过Feign调用）
        // 这里简化处理，直接从钱包服务获取
        List<WalletTransaction> transactions = walletService.getUserTransactions(userId);

        // 计算统计信息
        BigDecimal totalIncome = BigDecimal.ZERO;
        BigDecimal totalExpense = BigDecimal.ZERO;

        for (WalletTransaction transaction : transactions) {
            if ("RECHARGE".equals(transaction.getType()) ||
                    "RECEIVE".equals(transaction.getType()) ||
                    "REFUND".equals(transaction.getType())) {
                totalIncome = totalIncome.add(transaction.getAmount());
            } else if ("FREEZE".equals(transaction.getType()) ||
                    "PAY".equals(transaction.getType())) {
                totalExpense = totalExpense.add(transaction.getAmount());
            }
        }

        walletInfo.put("userId", userId);
        walletInfo.put("totalIncome", totalIncome);
        walletInfo.put("totalExpense", totalExpense);
        walletInfo.put("transactionCount", transactions.size());

        return Result.success(walletInfo);
    }

    /**
     * 获取我的交易记录
     */
    @GetMapping("/transactions")
    public Result<List<WalletTransaction>> getMyTransactions() {
        Long userId = StpUtil.getLoginIdAsLong();
        List<WalletTransaction> transactions = walletService.getUserTransactions(userId);
        return Result.success(transactions);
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
