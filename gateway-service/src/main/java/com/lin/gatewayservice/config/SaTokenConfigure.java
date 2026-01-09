package com.lin.gatewayservice.config;

import cn.dev33.satoken.reactor.filter.SaReactorFilter;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.util.SaResult;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import reactor.core.publisher.Mono;

/**
 * Uni-Bounty 网关 Sa-Token 鉴权配置
 */
@Configuration
public class SaTokenConfigure {

    /**
     * 全局过滤器：将登录用户ID传递给下游服务
     */
    @Bean
    public GlobalFilter userIdGlobalFilter() {
        return (exchange, chain) -> {
            // 如果用户已登录，将 userId 添加到请求头
            if (StpUtil.isLogin()) {
                String userId = StpUtil.getLoginIdAsString();
                ServerHttpRequest request = exchange.getRequest().mutate()
                        .header("X-User-Id", userId)
                        .build();
                return chain.filter(exchange.mutate().request(request).build());
            }
            return chain.filter(exchange);
        };
    }
    
    @Bean
    public SaReactorFilter getSaReactorFilter() {
        System.out.println("========================================");
        System.out.println("   🔐 Sa-Token 鉴权配置已加载");
        System.out.println("========================================");

        return new SaReactorFilter()
                // 拦截所有路由
                .addInclude("/**")

                // 排除不需要鉴权的路由
                .addExclude("/user/login", "/user/register")
                // 排除任务列表和详情的查看（游客可见）
                .addExclude("/task/waiting", "/task/*/", "/search/task", "/search/hot")

                // 鉴权方法
                .setAuth(obj -> {
                    // ============ 需要登录才能访问的路由 ============
                    
                    // 任务相关（除了查看列表和详情）
                    SaRouter.match("/task/publish", r -> StpUtil.checkLogin());
                    SaRouter.match("/task/*/grab", r -> StpUtil.checkLogin());
                    SaRouter.match("/task/*/submit", r -> StpUtil.checkLogin());
                    SaRouter.match("/task/*/confirm", r -> StpUtil.checkLogin());
                    SaRouter.match("/task/*/cancel", r -> StpUtil.checkLogin());
                    SaRouter.match("/task/*/uploadImage", r -> StpUtil.checkLogin());
                    SaRouter.match("/task/my/**", r -> StpUtil.checkLogin());

                    // 订单相关（全部需要登录）
                    SaRouter.match("/order/**", r -> StpUtil.checkLogin());

                    // 搜索相关（搜索历史需要登录）
                    SaRouter.match("/search/history", r -> StpUtil.checkLogin());

                    // 上传相关（需要登录）
                    SaRouter.match("/upload/**", r -> StpUtil.checkLogin());

                    // 消息相关（全部需要登录）
                    SaRouter.match("/message/**", r -> StpUtil.checkLogin());

                    // 钱包相关（全部需要登录）
                    SaRouter.match("/wallet/**", r -> StpUtil.checkLogin());

                    // 用户信息（除了登录注册和公开查看）
                    SaRouter.match("/user/info", r -> StpUtil.checkLogin());
                    SaRouter.match("/user/profile", r -> StpUtil.checkLogin());
                    SaRouter.match("/user/logout", r -> StpUtil.checkLogin());
                    // 除了特定排除的，所有 /user/* 都需要登录
                    SaRouter.match("/user/*", r -> StpUtil.checkLogin());
                })

                // 异常处理方法
                .setError(e -> {
                    System.out.println("🚫 鉴权失败: " + e.getMessage());
                    return SaResult.error("未登录或登录已过期，请重新登录").setCode(401);
                });
    }
}
