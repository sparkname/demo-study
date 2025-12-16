package com.lin.userservice.controller;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lin.userservice.entity.User;
import com.lin.userservice.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserMapper userMapper;

    // 登录接口
    @RequestMapping("/login")
    public SaResult login(@RequestParam("username") String username, @RequestParam("password") String password) {
        // 1. 去数据库查用户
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

        // 3. ★★★ 核心：登录，Sa-Token 会生成 Token 并存入 Redis ★★★
        StpUtil.login(user.getId());

        // 4. 返回 Token 给前端
        return SaResult.data(StpUtil.getTokenInfo());
    }

    // 登出接口
    @RequestMapping("/logout")
    public SaResult logout() {
        StpUtil.logout();
        return SaResult.ok("注销成功");
    }
}