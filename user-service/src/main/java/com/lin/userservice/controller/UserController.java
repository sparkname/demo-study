package com.lin.userservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lin.userservice.entity.User;
import com.lin.userservice.mapper.UserMapper;
import com.lin.userservice.dto.RegisterDTO;
import com.lin.userservice.dto.UserVO;
import com.lin.userservice.util.PasswordUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import com.lin.userservice.service.InviteService;
import com.lin.userservice.service.CreditService;
import com.lin.userservice.entity.CreditLog;
import com.lin.userservice.entity.InviteReward;

/**
 * Uni-Bounty 用户控制器
 * 提供登录、注册、用户信息查询等功能
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordUtil passwordUtil;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private InviteService inviteService;

    @Autowired
    private CreditService creditService;

    // 登录限流：同一用户名5分钟内最多尝试5次
    private static final String LOGIN_ATTEMPT_KEY = "login:attempt:";
    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final long LOGIN_LOCK_MINUTES = 5;

    /**
     * 用户登录
     * 使用 Sentinel 限流和防刷机制
     */
    @PostMapping("/login")
    @SentinelResource(value = "userLogin", blockHandler = "loginBlockHandler")
    public SaResult login(@RequestParam("username") String username,
            @RequestParam("password") String password) {

        // 防刷检查：检查登录尝试次数
        String attemptKey = LOGIN_ATTEMPT_KEY + username;
        String attempts = redisTemplate.opsForValue().get(attemptKey);
        if (attempts != null && Integer.parseInt(attempts) >= MAX_LOGIN_ATTEMPTS) {
            return SaResult.error("登录尝试次数过多，请" + LOGIN_LOCK_MINUTES + "分钟后再试");
        }

        // 1. 查询用户（支持用户名或手机号登录）
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username).or().eq("phone", username);
        User user = userMapper.selectOne(wrapper);

        // 2. 校验账号密码（使用 BCrypt）
        if (user == null) {
            incrementLoginAttempts(attemptKey);
            return SaResult.error("用户不存在");
        }
        if (!passwordUtil.matches(password, user.getPassword())) {
            incrementLoginAttempts(attemptKey);
            return SaResult.error("密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            return SaResult.error("账号已被禁用");
        }

        // 登录成功，清除登录尝试记录
        redisTemplate.delete(attemptKey);

        // 3. Sa-Token 登录，生成 Token 并存入 Redis
        StpUtil.login(user.getId());

        // 4. 构造返回数据
        Map<String, Object> result = new HashMap<>();
        result.put("tokenInfo", StpUtil.getTokenInfo());
        result.put("userInfo", toUserVO(user));

        return SaResult.data(result);
    }

    /**
     * 登录限流降级处理
     */
    public SaResult loginBlockHandler(String username, String password, BlockException ex) {
        return SaResult.error("系统繁忙，请稍后再试");
    }

    /**
     * 增加登录尝试次数
     */
    private void incrementLoginAttempts(String attemptKey) {
        String attempts = redisTemplate.opsForValue().get(attemptKey);
        if (attempts == null) {
            redisTemplate.opsForValue().set(attemptKey, "1", LOGIN_LOCK_MINUTES, TimeUnit.MINUTES);
        } else {
            redisTemplate.opsForValue().increment(attemptKey);
        }
    }

    /**
     * 用户注册
     * 使用 Sentinel 限流
     * 新用户赠送100元初始余额（新手奖励）
     */
    @PostMapping("/register")
    @SentinelResource(value = "userRegister", blockHandler = "registerBlockHandler")
    public SaResult register(@RequestBody RegisterDTO dto) {
        // 1. 检查用户名是否已存在
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", dto.getUsername());
        if (userMapper.selectCount(wrapper) > 0) {
            return SaResult.error("用户名已存在");
        }

        // 2. 创建用户（密码使用 BCrypt 加密）
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(passwordUtil.encode(dto.getPassword())); // BCrypt 加密密码
        user.setNickname(dto.getNickname() != null ? dto.getNickname() : "用户" + dto.getUsername());
        user.setPhone(dto.getPhone());
        user.setRole("STUDENT");

        // 🎁 新手奖励：赠送100元初始余额
        user.setBalance(new BigDecimal("100.00"));
        user.setFrozenBalance(BigDecimal.ZERO);
        user.setReputationScore(100);
        user.setStatus(1);
        user.setInviteCount(0);

        userMapper.insert(user);

        // 3. 处理邀请码绑定
        if (dto.getInviteCode() != null && !dto.getInviteCode().isEmpty()) {
            boolean bound = inviteService.bindInviter(user.getId(), dto.getInviteCode());
            if (bound) {
                System.out.println("🎉 邀请码绑定成功: " + dto.getInviteCode());
            }
        }

        System.out.println("✅ 新用户注册成功，ID: " + user.getId() + "，赠送100元新手奖励");

        return SaResult.ok("注册成功").setData(user.getId());
    }

    /**
     * 注册限流降级处理
     */
    public SaResult registerBlockHandler(RegisterDTO dto, BlockException ex) {
        return SaResult.error("注册请求过于频繁，请稍后再试");
    }

    /**
     * 获取当前登录用户信息
     */
    @GetMapping("/info")
    public SaResult getCurrentUserInfo() {
        // 检查是否登录
        if (!StpUtil.isLogin()) {
            return SaResult.error("未登录");
        }

        Long userId = StpUtil.getLoginIdAsLong();
        User user = userMapper.selectById(userId);

        if (user == null) {
            return SaResult.error("用户不存在");
        }

        return SaResult.data(toUserVO(user));
    }

    /**
     * 根据ID获取用户信息（供其他服务调用）
     */
    @GetMapping("/{id}")
    public SaResult getUserById(@PathVariable("id") Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            return SaResult.error("用户不存在");
        }
        return SaResult.data(toUserVO(user));
    }

    /**
     * 获取用户余额（供钱包服务调用）
     */
    @GetMapping("/{id}/balance")
    public SaResult getUserBalance(@PathVariable("id") Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            return SaResult.error("用户不存在");
        }
        Map<String, Object> balanceInfo = new HashMap<>();
        balanceInfo.put("balance", user.getBalance());
        balanceInfo.put("frozenBalance", user.getFrozenBalance());
        return SaResult.data(balanceInfo);
    }

    /**
     * 更新用户余额（内部接口，供钱包服务Feign调用）
     */
    @PostMapping("/internal/updateBalance")
    public Map<String, Object> updateBalance(@RequestParam("userId") Long userId,
            @RequestParam("amount") BigDecimal amount,
            @RequestParam("type") String type) {
        // 🔍 加这行日志
        System.out.println("💰【User服务】收到扣款请求: 用户=" + userId + ", 金额=" + amount + ", 类型=" + type);
        User user = userMapper.selectById(userId);
        Map<String, Object> result = new HashMap<>();
        if (user == null) {
            result.put("code", 500);
            result.put("msg", "用户不存在");
            return result;
        }

        try {
            switch (type) {
                case "ADD":
                    user.setBalance(user.getBalance().add(amount));
                    break;
                case "SUBTRACT":
                    if (user.getBalance().compareTo(amount) < 0) {
                        result.put("code", 500);
                        result.put("msg", "余额不足");
                        return result;
                    }
                    user.setBalance(user.getBalance().subtract(amount));
                    break;
                case "FREEZE":
                    if (user.getBalance().compareTo(amount) < 0) {
                        result.put("code", 500);
                        result.put("msg", "余额不足，无法冻结");
                        return result;
                    }
                    user.setBalance(user.getBalance().subtract(amount));
                    user.setFrozenBalance(user.getFrozenBalance().add(amount));
                    break;
                case "UNFREEZE":
                    if (user.getFrozenBalance().compareTo(amount) < 0) {
                        result.put("code", 500);
                        result.put("msg", "冻结余额不足");
                        return result;
                    }
                    user.setFrozenBalance(user.getFrozenBalance().subtract(amount));
                    user.setBalance(user.getBalance().add(amount));
                    break;
                case "TRANSFER":
                    if (user.getFrozenBalance().compareTo(amount) < 0) {
                        result.put("code", 500);
                        result.put("msg", "冻结余额不足");
                        return result;
                    }
                    user.setFrozenBalance(user.getFrozenBalance().subtract(amount));
                    break;
                default:
                    result.put("code", 500);
                    result.put("msg", "未知操作类型");
                    return result;
            }

            userMapper.updateById(user);
            System.out.println("✅【User服务】数据库更新完成！当前余额: " + user.getBalance() + ", 冻结余额: " + user.getFrozenBalance());

            // ⚠️ 关键：一定要返回 msg="ok"
            result.put("code", 200);
            result.put("msg", "ok");
            return result;

        } catch (Exception e) {
            e.printStackTrace();
            result.put("code", 500);
            result.put("msg", "系统异常: " + e.getMessage());
            return result;
        }
    }

    /**
     * 更新信誉分（内部接口）
     */
    @PostMapping("/internal/updateReputation")
    public SaResult updateReputation(@RequestParam("userId") Long userId,
            @RequestParam("delta") Integer delta) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return SaResult.error("用户不存在");
        }

        int newScore = user.getReputationScore() + delta;
        newScore = Math.max(0, Math.min(100, newScore)); // 限制在 0-100
        user.setReputationScore(newScore);
        userMapper.updateById(user);

        return SaResult.ok("信誉分更新成功");
    }

    /**
     * 登出
     */
    @PostMapping("/logout")
    public SaResult logout() {
        StpUtil.logout();
        return SaResult.ok("注销成功");
    }

    /**
     * 获取用户资料（当前登录用户）
     */
    @GetMapping("/profile")
    public SaResult getUserProfile() {
        if (!StpUtil.isLogin()) {
            return SaResult.error("未登录");
        }

        Long userId = StpUtil.getLoginIdAsLong();
        User user = userMapper.selectById(userId);

        if (user == null) {
            return SaResult.error("用户不存在");
        }

        return SaResult.data(toUserVO(user));
    }

    /**
     * 修改用户资料
     */
    @PutMapping("/profile")
    public SaResult updateUserProfile(@RequestBody Map<String, Object> profileData) {
        if (!StpUtil.isLogin()) {
            return SaResult.error("未登录");
        }

        Long userId = StpUtil.getLoginIdAsLong();
        User user = userMapper.selectById(userId);

        if (user == null) {
            return SaResult.error("用户不存在");
        }

        // 允许修改的字段
        if (profileData.containsKey("nickname")) {
            user.setNickname((String) profileData.get("nickname"));
        }
        if (profileData.containsKey("avatar")) {
            user.setAvatar((String) profileData.get("avatar"));
        }
        if (profileData.containsKey("phone")) {
            String newPhone = (String) profileData.get("phone");
            // 检查手机号是否已被使用
            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getPhone, newPhone).ne(User::getId, userId);
            if (userMapper.selectCount(wrapper) > 0) {
                return SaResult.error("该手机号已被使用");
            }
            user.setPhone(newPhone);
        }

        userMapper.updateById(user);

        // 清除用户信息缓存
        redisTemplate.delete("user:info:" + userId);

        return SaResult.ok("资料更新成功").setData(toUserVO(user));
    }

    /**
     * 更新用户头像（通过URL）
     * 前端应先调用 stock-service 的 /upload/image 上传图片获取URL，再调用此接口更新
     */
    @PostMapping("/avatar/update")
    public SaResult updateAvatar(@RequestBody Map<String, String> params) {
        if (!StpUtil.isLogin()) {
            return SaResult.error("未登录");
        }

        String avatarUrl = params.get("avatarUrl");
        if (avatarUrl == null || avatarUrl.isEmpty()) {
            return SaResult.error("头像URL不能为空");
        }

        Long userId = StpUtil.getLoginIdAsLong();
        User user = userMapper.selectById(userId);

        if (user == null) {
            return SaResult.error("用户不存在");
        }

        // 记录旧头像
        String oldAvatar = user.getAvatar();

        // 更新头像
        user.setAvatar(avatarUrl);
        userMapper.updateById(user);

        // 清除用户信息缓存
        redisTemplate.delete("user:info:" + userId);

        Map<String, Object> result = new HashMap<>();
        result.put("avatarUrl", avatarUrl);
        result.put("oldAvatar", oldAvatar);

        return SaResult.ok("头像更新成功").setData(result);
    }

    /**
     * 内部接口：获取用户详情（供其他微服务 Feign 调用）
     */
    @GetMapping("/internal/getUserDetail")
    public Map<String, Object> getUserDetail(@RequestParam("userId") Long userId) {
        Map<String, Object> result = new HashMap<>();
        User user = userMapper.selectById(userId);
        if (user == null) {
            result.put("success", false);
            result.put("message", "用户不存在");
            return result;
        }

        result.put("success", true);
        result.put("id", user.getId());
        result.put("nickname", user.getNickname());
        result.put("avatar", user.getAvatar());
        result.put("reputationScore", user.getReputationScore());
        result.put("balance", user.getBalance());
        result.put("frozenBalance", user.getFrozenBalance());
        return result;
    }

    /**
     * 将 User 转换为 UserVO（隐藏敏感信息）
     */
    private UserVO toUserVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setPhone(user.getPhone());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setBalance(user.getBalance());
        vo.setFrozenBalance(user.getFrozenBalance());
        vo.setReputationScore(user.getReputationScore());
        return vo;
    }

    // ============================================================
    // 邀请奖励相关接口
    // ============================================================

    /**
     * 获取或生成我的邀请码
     */
    @GetMapping("/invite-code")
    public SaResult getInviteCode() {
        if (!StpUtil.isLogin()) {
            return SaResult.error("未登录");
        }

        Long userId = StpUtil.getLoginIdAsLong();
        String inviteCode = inviteService.generateInviteCode(userId);

        if (inviteCode == null) {
            return SaResult.error("生成邀请码失败");
        }

        return SaResult.data(inviteCode);
    }

    /**
     * 获取邀请统计
     */
    @GetMapping("/invite-stats")
    public SaResult getInviteStats() {
        if (!StpUtil.isLogin()) {
            return SaResult.error("未登录");
        }

        Long userId = StpUtil.getLoginIdAsLong();
        InviteService.InviteStats stats = inviteService.getInviteStats(userId);

        if (stats == null) {
            return SaResult.error("获取统计失败");
        }

        return SaResult.data(stats);
    }

    /**
     * 获取邀请记录列表
     */
    @GetMapping("/invite-records")
    public SaResult getInviteRecords() {
        if (!StpUtil.isLogin()) {
            return SaResult.error("未登录");
        }

        Long userId = StpUtil.getLoginIdAsLong();
        List<InviteReward> records = inviteService.getInviteRecords(userId);

        return SaResult.data(records);
    }

    // ============================================================
    // 信用分相关接口
    // ============================================================

    /**
     * 获取信用分信息
     */
    @GetMapping("/credit")
    public SaResult getCreditInfo() {
        if (!StpUtil.isLogin()) {
            return SaResult.error("未登录");
        }

        Long userId = StpUtil.getLoginIdAsLong();
        CreditService.CreditInfo info = creditService.getCreditInfo(userId);

        if (info == null) {
            return SaResult.error("获取信用分失败");
        }

        return SaResult.data(info);
    }

    /**
     * 获取信用分变更历史
     */
    @GetMapping("/credit-history")
    public SaResult getCreditHistory(
            @RequestParam(value = "limit", defaultValue = "20") int limit) {
        if (!StpUtil.isLogin()) {
            return SaResult.error("未登录");
        }

        Long userId = StpUtil.getLoginIdAsLong();
        List<CreditLog> history = creditService.getCreditHistory(userId, limit);

        return SaResult.data(history);
    }

    /**
     * 内部接口：发放邀请奖励
     */
    @PostMapping("/internal/issueInviteReward")
    public Map<String, Object> issueInviteReward(@RequestParam("inviteeId") Long inviteeId) {
        Map<String, Object> result = new HashMap<>();
        boolean success = inviteService.issueReward(inviteeId);
        result.put("success", success);
        result.put("message", success ? "奖励发放成功" : "无待发放奖励");
        return result;
    }

    /**
     * 内部接口：更新信用分
     */
    @PostMapping("/internal/updateCredit")
    public Map<String, Object> updateCreditInternal(
            @RequestParam("userId") Long userId,
            @RequestParam("delta") int delta,
            @RequestParam("reason") String reason,
            @RequestParam(value = "relatedType", required = false) String relatedType,
            @RequestParam(value = "relatedId", required = false) Long relatedId) {
        Map<String, Object> result = new HashMap<>();
        try {
            int newScore = creditService.updateCredit(userId, delta, reason, relatedType, relatedId);
            result.put("success", true);
            result.put("newScore", newScore);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }
}