package com.lin.orderservice.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lin.orderservice.entity.WalletTransaction;
import com.lin.orderservice.feign.UserFeignClient;
import com.lin.orderservice.mapper.WalletTransactionMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 钱包服务
 * 处理余额冻结、解冻、转账等核心资金操作
 */
@Service
public class WalletService {

    @Autowired
    private WalletTransactionMapper transactionMapper;

    @Autowired
    private UserFeignClient userFeignClient;

    /**
     * 冻结余额（发布任务时托管赏金）
     */
    @Transactional
    public Map<String, Object> freezeBalance(Long userId, BigDecimal amount, Long taskId) {
        Map<String, Object> result = new HashMap<>();

        // 1. 调用用户服务冻结余额
        Map<String, Object> freezeResult = userFeignClient.updateBalance(userId, amount, "FREEZE");
        
        if (freezeResult == null || !"ok".equals(freezeResult.get("msg"))) {
            result.put("success", false);
            result.put("message", freezeResult != null ? freezeResult.get("msg") : "用户服务异常");
            return result;
        }

        // 2. 记录交易流水
        WalletTransaction transaction = new WalletTransaction();
        transaction.setUserId(userId);
        transaction.setAmount(amount);
        transaction.setType(WalletTransaction.TYPE_DEPOSIT);
        transaction.setTaskId(taskId);
        transaction.setDescription("发布任务托管赏金");
        transaction.setStatus(1);
        transactionMapper.insert(transaction);

        result.put("success", true);
        result.put("transactionId", transaction.getId());
        result.put("message", "冻结成功");
        return result;
    }

    /**
     * 支付给猎人（任务验收通过后，从发布者冻结余额转到猎人余额）
     */
    @Transactional
    public Map<String, Object> payToHunter(Long publisherId, Long hunterId, BigDecimal amount, Long taskId) {
        Map<String, Object> result = new HashMap<>();

        // 1. 从发布者冻结余额中扣除
        Map<String, Object> transferResult = userFeignClient.updateBalance(publisherId, amount, "TRANSFER");
        if (transferResult == null || !"ok".equals(transferResult.get("msg"))) {
            result.put("success", false);
            result.put("message", "发布者冻结余额不足");
            return result;
        }

        // 2. 增加猎人余额
        Map<String, Object> addResult = userFeignClient.updateBalance(hunterId, amount, "ADD");
        if (addResult == null || !"ok".equals(addResult.get("msg"))) {
            // 如果失败，需要回滚（这里依赖 Seata 全局事务）
            result.put("success", false);
            result.put("message", "猎人入账失败");
            throw new RuntimeException("猎人入账失败，触发回滚");
        }

        // 3. 记录交易流水 - 发布者支出
        WalletTransaction publisherTx = new WalletTransaction();
        publisherTx.setUserId(publisherId);
        publisherTx.setAmount(amount.negate()); // 负数表示支出
        publisherTx.setType(WalletTransaction.TYPE_RELEASE);
        publisherTx.setTaskId(taskId);
        publisherTx.setDescription("任务完成，支付赏金给猎人");
        publisherTx.setStatus(1);
        transactionMapper.insert(publisherTx);

        // 4. 记录交易流水 - 猎人收入
        WalletTransaction hunterTx = new WalletTransaction();
        hunterTx.setUserId(hunterId);
        hunterTx.setAmount(amount);
        hunterTx.setType(WalletTransaction.TYPE_EARN);
        hunterTx.setTaskId(taskId);
        hunterTx.setDescription("完成任务，获得赏金");
        hunterTx.setStatus(1);
        transactionMapper.insert(hunterTx);

        result.put("success", true);
        result.put("message", "支付成功");
        return result;
    }

    /**
     * 退还冻结金额（取消任务时）
     */
    @Transactional
    public Map<String, Object> refundFreeze(Long userId, BigDecimal amount, Long taskId) {
        Map<String, Object> result = new HashMap<>();

        // 1. 调用用户服务解冻余额
        Map<String, Object> unfreezeResult = userFeignClient.updateBalance(userId, amount, "UNFREEZE");
        
        if (unfreezeResult == null || !"ok".equals(unfreezeResult.get("msg"))) {
            result.put("success", false);
            result.put("message", unfreezeResult != null ? unfreezeResult.get("msg") : "用户服务异常");
            return result;
        }

        // 2. 记录交易流水
        WalletTransaction transaction = new WalletTransaction();
        transaction.setUserId(userId);
        transaction.setAmount(amount);
        transaction.setType(WalletTransaction.TYPE_REFUND);
        transaction.setTaskId(taskId);
        transaction.setDescription("取消任务，退还托管赏金");
        transaction.setStatus(1);
        transactionMapper.insert(transaction);

        result.put("success", true);
        result.put("message", "退款成功");
        return result;
    }

    /**
     * 充值（模拟）
     */
    @Transactional
    public Map<String, Object> recharge(Long userId, BigDecimal amount) {
        Map<String, Object> result = new HashMap<>();

        // 1. 调用用户服务增加余额
        Map<String, Object> addResult = userFeignClient.updateBalance(userId, amount, "ADD");
        
        if (addResult == null || !"ok".equals(addResult.get("msg"))) {
            result.put("success", false);
            result.put("message", "充值失败");
            return result;
        }

        // 2. 记录交易流水
        WalletTransaction transaction = new WalletTransaction();
        transaction.setUserId(userId);
        transaction.setAmount(amount);
        transaction.setType(WalletTransaction.TYPE_RECHARGE);
        transaction.setDescription("账户充值");
        transaction.setStatus(1);
        transactionMapper.insert(transaction);

        result.put("success", true);
        result.put("message", "充值成功");
        return result;
    }

    /**
     * 获取用户交易记录
     */
    public List<WalletTransaction> getUserTransactions(Long userId) {
        QueryWrapper<WalletTransaction> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId);
        wrapper.orderByDesc("create_time");
        return transactionMapper.selectList(wrapper);
    }

    /**
     * 更新交易记录的任务ID
     */
    public void updateTransactionTaskId(Long transactionId, Long taskId) {
        WalletTransaction tx = transactionMapper.selectById(transactionId);
        if (tx != null) {
            tx.setTaskId(taskId);
            transactionMapper.updateById(tx);
        }
    }
}
