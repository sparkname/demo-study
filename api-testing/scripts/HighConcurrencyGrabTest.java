package com.lin.stockservice.test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 🔥 高并发抢单测试工具 (Java 版本)
 * 
 * 使用 CountDownLatch + ThreadPoolExecutor 实现的精准并发测试
 * 
 * 特点:
 * 1. 使用 CountDownLatch 确保所有线程同时发起请求
 * 2. 使用 HttpClient (Java 11+) 异步非阻塞发送请求
 * 3. 统计成功数、失败数、限流数(HTTP 429)、响应时间分布
 * 
 * 运行方式:
 *   // 方式1: 在 IDE 中直接运行 main 方法
 *   // 方式2: 编译后运行
 *   javac HighConcurrencyGrabTest.java
 *   java HighConcurrencyGrabTest 500 1001 http://localhost:8082
 */
public class HighConcurrencyGrabTest {

    // ==================== 配置参数 ====================
    private static final String DEFAULT_BASE_URL = "http://localhost:8082";
    private static final int DEFAULT_CONCURRENT_USERS = 500;
    private static final long DEFAULT_TASK_ID = 1001L;
    private static final int CONNECTION_TIMEOUT_SECONDS = 30;

    // ==================== 统计计数器 ====================
    private final AtomicInteger totalRequests = new AtomicInteger(0);
    private final AtomicInteger successCount = new AtomicInteger(0);
    private final AtomicInteger failCount = new AtomicInteger(0);
    private final AtomicInteger rateLimitedCount = new AtomicInteger(0);  // HTTP 429
    private final AtomicInteger errorCount = new AtomicInteger(0);        // 网络/其他错误
    private final AtomicLong totalResponseTime = new AtomicLong(0);
    private final CopyOnWriteArrayList<Long> responseTimes = new CopyOnWriteArrayList<>();

    // ==================== 测试参数 ====================
    private final String baseUrl;
    private final long taskId;
    private final int concurrentUsers;
    private final List<String> tokens;

    // ==================== HTTP 客户端 ====================
    private final HttpClient httpClient;

    /**
     * 构造函数
     */
    public HighConcurrencyGrabTest(String baseUrl, long taskId, int concurrentUsers, List<String> tokens) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.taskId = taskId;
        this.concurrentUsers = concurrentUsers;
        this.tokens = tokens != null ? tokens : generateMockTokens(concurrentUsers);

        // 创建 HTTP 客户端 (Java 11+)
        this.httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(CONNECTION_TIMEOUT_SECONDS))
                .build();
    }

    /**
     * 生成模拟 Token
     * 实际场景需要预先登录获取真实 Token
     */
    private List<String> generateMockTokens(int count) {
        List<String> mockTokens = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            mockTokens.add("test_user_token_" + (i + 1));
        }
        return mockTokens;
    }

    /**
     * 执行单个用户的抢单请求
     */
    private RequestResult doGrab(int userIndex, CountDownLatch startLatch, CountDownLatch finishLatch) {
        long userId = userIndex + 1;
        String token = tokens.get(userIndex % tokens.size());

        try {
            // 等待所有线程就绪，确保同时发起请求
            startLatch.await();

            // 记录开始时间
            long startTime = System.nanoTime();

            // 构建请求
            String url = String.format("%s/task/%d/grab", baseUrl, taskId);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Authorization", "Bearer " + token)
                    .header("X-User-Id", String.valueOf(userId))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.noBody())
                    .timeout(Duration.ofSeconds(CONNECTION_TIMEOUT_SECONDS))
                    .build();

            // 发送请求
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            // 记录响应时间
            long elapsedMs = (System.nanoTime() - startTime) / 1_000_000;
            responseTimes.add(elapsedMs);
            totalResponseTime.addAndGet(elapsedMs);
            totalRequests.incrementAndGet();

            // 解析响应
            int statusCode = response.statusCode();
            String body = response.body();

            if (statusCode == 429) {
                rateLimitedCount.incrementAndGet();
                return new RequestResult(userId, false, statusCode, elapsedMs, "被限流");
            }

            // 简单解析 JSON (假设格式为 {"success":true/false,"message":"..."})
            boolean success = body.contains("\"success\":true") || body.contains("\"success\": true");
            String message = extractMessage(body);

            if (success) {
                successCount.incrementAndGet();
            } else {
                failCount.incrementAndGet();
            }

            return new RequestResult(userId, success, statusCode, elapsedMs, message);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            errorCount.incrementAndGet();
            totalRequests.incrementAndGet();
            return new RequestResult(userId, false, 0, 0, "中断: " + e.getMessage());
        } catch (IOException e) {
            errorCount.incrementAndGet();
            totalRequests.incrementAndGet();
            return new RequestResult(userId, false, 0, 0, "网络错误: " + e.getMessage());
        } finally {
            finishLatch.countDown();
        }
    }

    /**
     * 从 JSON 响应中提取 message 字段
     */
    private String extractMessage(String json) {
        int start = json.indexOf("\"message\":\"");
        if (start == -1) {
            start = json.indexOf("\"message\": \"");
            if (start == -1) return "";
        }
        start = json.indexOf("\"", start + 10) + 1;
        int end = json.indexOf("\"", start);
        if (end == -1) return "";
        return json.substring(start, end);
    }

    /**
     * 运行高并发测试
     */
    public TestResult runTest() throws InterruptedException {
        System.out.println("\n🚀 开始高并发测试 (Java CountDownLatch 版本)");
        System.out.println("   - 并发用户数: " + concurrentUsers);
        System.out.println("   - 目标任务ID: " + taskId);
        System.out.println("   - 接口地址: " + baseUrl + "/task/" + taskId + "/grab");
        System.out.println("-".repeat(60));

        // 创建线程池
        ExecutorService executor = Executors.newFixedThreadPool(concurrentUsers);

        // CountDownLatch: 用于确保所有线程同时发起请求
        CountDownLatch startLatch = new CountDownLatch(1);      // 启动信号
        CountDownLatch finishLatch = new CountDownLatch(concurrentUsers); // 完成信号

        // 记录总耗时
        long testStartTime = System.nanoTime();

        // 提交所有任务
        List<Future<RequestResult>> futures = new ArrayList<>(concurrentUsers);
        for (int i = 0; i < concurrentUsers; i++) {
            final int userIndex = i;
            futures.add(executor.submit(() -> doGrab(userIndex, startLatch, finishLatch)));
        }

        // 🔥 释放所有线程，同时发起请求
        System.out.println("⏳ 所有线程已就绪，3...2...1...开始!");
        Thread.sleep(100); // 给线程一点时间进入 await 状态
        startLatch.countDown();

        // 等待所有请求完成
        finishLatch.await(60, TimeUnit.SECONDS);

        long testEndTime = System.nanoTime();
        long totalTestTimeMs = (testEndTime - testStartTime) / 1_000_000;

        // 关闭线程池
        executor.shutdown();

        // 构建结果
        return new TestResult(
                totalRequests.get(),
                successCount.get(),
                failCount.get(),
                rateLimitedCount.get(),
                errorCount.get(),
                totalTestTimeMs,
                new ArrayList<>(responseTimes)
        );
    }

    // ==================== 数据类 ====================

    /**
     * 单个请求的结果
     */
    public static class RequestResult {
        public final long userId;
        public final boolean success;
        public final int statusCode;
        public final long responseTimeMs;
        public final String message;

        public RequestResult(long userId, boolean success, int statusCode, long responseTimeMs, String message) {
            this.userId = userId;
            this.success = success;
            this.statusCode = statusCode;
            this.responseTimeMs = responseTimeMs;
            this.message = message;
        }
    }

    /**
     * 测试统计结果
     */
    public static class TestResult {
        public final int totalRequests;
        public final int successCount;
        public final int failCount;
        public final int rateLimitedCount;
        public final int errorCount;
        public final long totalTimeMs;
        public final List<Long> responseTimes;

        public TestResult(int totalRequests, int successCount, int failCount,
                          int rateLimitedCount, int errorCount, long totalTimeMs,
                          List<Long> responseTimes) {
            this.totalRequests = totalRequests;
            this.successCount = successCount;
            this.failCount = failCount;
            this.rateLimitedCount = rateLimitedCount;
            this.errorCount = errorCount;
            this.totalTimeMs = totalTimeMs;
            this.responseTimes = responseTimes;
        }

        /**
         * 计算百分位数
         */
        private long percentile(int p) {
            if (responseTimes.isEmpty()) return 0;
            List<Long> sorted = new ArrayList<>(responseTimes);
            sorted.sort(Long::compareTo);
            int index = (int) Math.ceil(p / 100.0 * sorted.size()) - 1;
            return sorted.get(Math.max(0, Math.min(index, sorted.size() - 1)));
        }

        /**
         * 打印统计结果
         */
        public void printSummary() {
            long avgTime = responseTimes.isEmpty() ? 0 :
                    responseTimes.stream().mapToLong(Long::longValue).sum() / responseTimes.size();
            long maxTime = responseTimes.isEmpty() ? 0 :
                    responseTimes.stream().max(Long::compareTo).orElse(0L);
            long minTime = responseTimes.isEmpty() ? 0 :
                    responseTimes.stream().min(Long::compareTo).orElse(0L);

            System.out.println("\n" + "=".repeat(60));
            System.out.println("📊 测试结果统计");
            System.out.println("=".repeat(60));
            System.out.println("   总请求数: " + totalRequests);
            System.out.println("   抢单成功数: " + successCount);
            System.out.println("   抢单失败数 (已被抢走): " + failCount);
            System.out.println("   被限流数 (HTTP 429): " + rateLimitedCount);
            System.out.println("   网络/错误数: " + errorCount);
            System.out.println("   总耗时 (ms): " + totalTimeMs);
            System.out.println("   平均响应时间 (ms): " + avgTime);
            System.out.println("   P50 响应时间 (ms): " + percentile(50));
            System.out.println("   P95 响应时间 (ms): " + percentile(95));
            System.out.println("   P99 响应时间 (ms): " + percentile(99));
            System.out.println("   最大响应时间 (ms): " + maxTime);
            System.out.println("   最小响应时间 (ms): " + minTime);
            if (totalTimeMs > 0) {
                System.out.println("   QPS: " + (totalRequests * 1000 / totalTimeMs));
            }
            System.out.println("=".repeat(60));

            // 超卖检测提示
            if (successCount > 1) {
                System.out.println("\n⚠️  警告: 检测到 " + successCount + " 个请求返回抢单成功！");
                System.out.println("   如果该任务只有1个名额，则可能存在超卖问题！");
                System.out.println("   请检查:");
                System.out.println("   1. 数据库中该任务的 hunter_id 字段");
                System.out.println("   2. 数据库中 status 字段的值");
                System.out.println("   3. Redis 中 task:status:{taskId} 的值");
            } else if (successCount == 1) {
                System.out.println("\n✅ 完美！只有 1 个请求抢单成功，分布式锁/原子操作生效！");
            } else {
                System.out.println("\n⚪ 没有请求抢单成功，可能任务状态不是待抢状态(0)");
            }
            System.out.println();
        }
    }

    // ==================== 主入口 ====================

    /**
     * 主函数
     *
     * 参数:
     *   args[0] - 并发用户数 (默认 500)
     *   args[1] - 任务ID (默认 1001)
     *   args[2] - 服务地址 (默认 http://localhost:8082)
     */
    public static void main(String[] args) {
        int concurrentUsers = DEFAULT_CONCURRENT_USERS;
        long taskId = DEFAULT_TASK_ID;
        String baseUrl = DEFAULT_BASE_URL;

        // 解析命令行参数
        if (args.length >= 1) {
            concurrentUsers = Integer.parseInt(args[0]);
        }
        if (args.length >= 2) {
            taskId = Long.parseLong(args[1]);
        }
        if (args.length >= 3) {
            baseUrl = args[2];
        }

        System.out.println("╔════════════════════════════════════════════════════════╗");
        System.out.println("║     🔥 高并发抢单测试工具 (Java CountDownLatch 版本)    ║");
        System.out.println("╚════════════════════════════════════════════════════════╝");

        HighConcurrencyGrabTest tester = new HighConcurrencyGrabTest(
                baseUrl, taskId, concurrentUsers, null);

        try {
            TestResult result = tester.runTest();
            result.printSummary();
        } catch (InterruptedException e) {
            System.err.println("❌ 测试被中断: " + e.getMessage());
            Thread.currentThread().interrupt();
        }
    }
}
