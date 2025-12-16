package com.lin.userservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lin.userservice.entity.User;
import com.lin.userservice.mapper.UserMapper;
import com.lin.userservice.dto.RegisterDTO;
import com.lin.userservice.dto.UserVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Uni-Bounty 用户控制器
 * 提供登录、注册、用户信息查询等功能
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserMapper userMapper;

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public SaResult login(@RequestParam("username") String username, 
                          @RequestParam("password") String password) {
        // 1. 查询用户
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", username);
        User user = userMapper.selectOne(wrapper);

        // 2. 校验账号密码
        if (user == null) {
            return SaResult.error("用户不存在");
        }
        if (!user.getPassword().equals(password)) {
            return SaResult.error("密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            return SaResult.error("账号已被禁用");
        }

        // 3. Sa-Token 登录，生成 Token 并存入 Redis
        StpUtil.login(user.getId());

        // 4. 构造返回数据
        Map<String, Object> result = new HashMap<>();
        result.put("tokenInfo", StpUtil.getTokenInfo());
        result.put("userInfo", toUserVO(user));
        
        return SaResult.data(result);
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public SaResult register(@RequestBody RegisterDTO dto) {
        // 1. 检查用户名是否已存在
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("username", dto.getUsername());
        if (userMapper.selectCount(wrapper) > 0) {
            return SaResult.error("用户名已存在");
        }

        // 2. 创建用户
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(dto.getPassword());
        user.setNickname(dto.getNickname() != null ? dto.getNickname() : "用户" + dto.getUsername());
        user.setPhone(dto.getPhone());
        user.setRole("STUDENT");
        user.setBalance(BigDecimal.ZERO);
        user.setFrozenBalance(BigDecimal.ZERO);
        user.setReputationScore(100);
        user.setStatus(1);

        userMapper.insert(user);
        
        return SaResult.ok("注册成功").setData(user.getId());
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
    public SaResult updateBalance(@RequestParam("userId") Long userId,
                                   @RequestParam("amount") BigDecimal amount,
                                   @RequestParam("type") String type) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return SaResult.error("用户不存在");
        }

        switch (type) {
            case "ADD":
                // 增加余额
                user.setBalance(user.getBalance().add(amount));
                break;
            case "SUBTRACT":
                // 减少余额
                if (user.getBalance().compareTo(amount) < 0) {
                    return SaResult.error("余额不足");
                }
                user.setBalance(user.getBalance().subtract(amount));
                break;
            case "FREEZE":
                // 冻结余额
                if (user.getBalance().compareTo(amount) < 0) {
                    return SaResult.error("余额不足，无法冻结");
                }
                user.setBalance(user.getBalance().subtract(amount));
                user.setFrozenBalance(user.getFrozenBalance().add(amount));
                break;
            case "UNFREEZE":
                // 解冻余额
                if (user.getFrozenBalance().compareTo(amount) < 0) {
                    return SaResult.error("冻结余额不足");
                }
                user.setFrozenBalance(user.getFrozenBalance().subtract(amount));
                user.setBalance(user.getBalance().add(amount));
                break;
            case "TRANSFER":
                // 从冻结余额转出（支付给他人，不返回自己余额）
                if (user.getFrozenBalance().compareTo(amount) < 0) {
                    return SaResult.error("冻结余额不足");
                }
                user.setFrozenBalance(user.getFrozenBalance().subtract(amount));
                break;
            default:
                return SaResult.error("未知操作类型");
        }

        userMapper.updateById(user);
        return SaResult.ok("余额更新成功");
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
}