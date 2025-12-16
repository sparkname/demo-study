package com.lin.gatewayservice.config;


import cn.dev33.satoken.reactor.filter.SaReactorFilter;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import org.springframework.beans.factory.annotation.Configurable;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SaTokenConfigure {
    @Bean
    public SaReactorFilter getSaReactorFilter() {
        System.out.println("---------- 1. Sa-Token 配置类已被加载 ----------"); // 启动时打印

        return new SaReactorFilter()
                // 拦截所有路由
                .addInclude("/**")

                // 鉴权方法
                .setAuth(obj -> {
                    System.out.println("---------- 2. 请求进入拦截器 ----------"); // 每次请求打印

                    SaRouter.match("/order/**", r -> {
                        System.out.println("---------- 3. 匹配到 /order 路径，准备检查登录 ----------");
                        StpUtil.checkLogin();
                    });
                })

                // 异常处理方法
                .setError(e -> {
                    System.out.println("---------- 4. 拦截成功，发生异常: " + e.getMessage());
                    return SaResult.error(e.getMessage());
                });
    }
}
