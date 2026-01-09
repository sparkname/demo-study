#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
🔥 高并发抢单测试脚本 (Python 版本)
基于 threading + concurrent.futures 实现的高并发压测工具

使用方法:
  python high-concurrency-test.py --users 500 --task_id 1001

功能:
  1. 模拟指定数量的并发用户同时请求抢单接口
  2. 每个请求使用不同的 Token (模拟不同用户)
  3. 统计成功数、失败数、限流数 (HTTP 429)、总耗时

依赖安装:
  pip install requests aiohttp
"""

import argparse
import time
import statistics
import asyncio
from concurrent.futures import ThreadPoolExecutor, as_completed
from dataclasses import dataclass, field
from typing import List, Dict, Optional
from threading import Lock
import requests
import json
import sys

# ==================== 配置区域 ====================
DEFAULT_BASE_URL = "http://localhost:8082"
DEFAULT_CONCURRENT_USERS = 500
DEFAULT_TASK_ID = 1001

# 测试前是否重置 Redis 状态（调用 /task/admin/reset-status/{taskId}）
RESET_STATUS_BEFORE_TEST = True

# 测试用户 Token 列表 (可以预先生成)
# 如果为空，则自动生成模拟 Token
TEST_USER_TOKENS: List[str] = []


def reset_task_status(base_url: str, task_id: int) -> bool:
    """
    调用后端接口重置任务的 Redis 状态
    确保任务状态是待抢(0)
    """
    try:
        url = f"{base_url.rstrip('/')}/task/admin/reset-status/{task_id}"
        response = requests.post(url, timeout=10)
        if response.status_code == 200:
            data = response.json()
            if data.get("code") == 200 and data.get("data", {}).get("success"):
                print(f"   ✅ 任务 {task_id} Redis 状态已重置为: {data['data'].get('redisStatus')}")
                return True
        print(f"   ⚠️ 重置失败: {response.text}")
        return False
    except Exception as e:
        print(f"   ❌ 重置状态失败: {e}")
        return False


# ==================== 数据结构 ====================
@dataclass
class RequestResult:
    """单个请求的结果"""
    user_id: int
    success: bool
    status_code: int
    response_time_ms: float
    message: str
    token: str = ""


@dataclass
class TestStatistics:
    """测试统计结果"""
    total_requests: int = 0
    success_count: int = 0
    fail_count: int = 0
    rate_limited_count: int = 0  # HTTP 429
    error_count: int = 0         # 网络/其他错误
    
    total_time_ms: float = 0
    response_times: List[float] = field(default_factory=list)
    
    lock: Lock = field(default_factory=Lock)
    
    def add_result(self, result: RequestResult):
        """线程安全地添加结果"""
        with self.lock:
            self.total_requests += 1
            self.response_times.append(result.response_time_ms)
            
            if result.status_code == 429:
                self.rate_limited_count += 1
            elif result.status_code == 0:  # 网络错误
                self.error_count += 1
            elif result.success:
                self.success_count += 1
            else:
                self.fail_count += 1
    
    def summary(self) -> Dict:
        """生成统计摘要"""
        avg_time = statistics.mean(self.response_times) if self.response_times else 0
        p50 = statistics.median(self.response_times) if self.response_times else 0
        p95 = self._percentile(95) if self.response_times else 0
        p99 = self._percentile(99) if self.response_times else 0
        max_time = max(self.response_times) if self.response_times else 0
        min_time = min(self.response_times) if self.response_times else 0
        
        return {
            "总请求数": self.total_requests,
            "抢单成功数": self.success_count,
            "抢单失败数 (已被抢走)": self.fail_count,
            "被限流数 (HTTP 429)": self.rate_limited_count,
            "网络/错误数": self.error_count,
            "总耗时 (ms)": round(self.total_time_ms, 2),
            "平均响应时间 (ms)": round(avg_time, 2),
            "P50 响应时间 (ms)": round(p50, 2),
            "P95 响应时间 (ms)": round(p95, 2),
            "P99 响应时间 (ms)": round(p99, 2),
            "最大响应时间 (ms)": round(max_time, 2),
            "最小响应时间 (ms)": round(min_time, 2),
            "QPS": round(self.total_requests / (self.total_time_ms / 1000), 2) if self.total_time_ms > 0 else 0
        }
    
    def _percentile(self, percentile: int) -> float:
        """计算百分位数"""
        if not self.response_times:
            return 0
        sorted_times = sorted(self.response_times)
        index = int(len(sorted_times) * percentile / 100)
        return sorted_times[min(index, len(sorted_times) - 1)]


# ==================== Token 生成器 ====================
class TokenGenerator:
    """
    Token 生成器
    
    实际场景中，你需要:
    1. 预先注册500个测试用户
    2. 调用 /user/login 接口获取每个用户的 Token
    3. 将 Token 保存到文件或列表中
    """
    
    @staticmethod
    def generate_mock_tokens(count: int) -> List[str]:
        """
        生成模拟 Token
        
        注意：这些是模拟 Token，实际测试时需要:
        1. 调用登录接口获取真实 Token
        2. 或者在后端临时关闭 Token 验证
        """
        return [f"test_user_token_{i+1}" for i in range(count)]
    
    @staticmethod
    def get_token_for_user(user_index: int, tokens: List[str]) -> str:
        """获取指定用户的 Token"""
        if tokens and user_index < len(tokens):
            return tokens[user_index]
        return f"test_user_token_{user_index + 1}"


# ==================== HTTP 客户端 ====================
class GrabTaskClient:
    """抢单 HTTP 客户端"""
    
    def __init__(self, base_url: str):
        self.base_url = base_url.rstrip('/')
        self.session = requests.Session()
        # 设置连接池大小
        adapter = requests.adapters.HTTPAdapter(
            pool_connections=100,
            pool_maxsize=100,
            max_retries=0  # 不重试，快速失败
        )
        self.session.mount('http://', adapter)
        self.session.mount('https://', adapter)
    
    def grab_task(self, task_id: int, user_id: int, token: str) -> RequestResult:
        """
        发起抢单请求
        
        请求格式:
          POST /task/{taskId}/grab
          Headers:
            - Authorization: Bearer {token}
            - X-User-Id: {userId}
        """
        url = f"{self.base_url}/task/{task_id}/grab"
        
        headers = {
            "Authorization": f"Bearer {token}",
            "X-User-Id": str(user_id),
            "Content-Type": "application/json"
        }
        
        start_time = time.perf_counter()
        
        try:
            response = self.session.post(
                url,
                headers=headers,
                timeout=30
            )
            
            elapsed_ms = (time.perf_counter() - start_time) * 1000
            
            # 解析响应
            try:
                data = response.json()
                success = data.get("success", False)
                message = data.get("message", "")
            except json.JSONDecodeError:
                success = False
                message = response.text[:100]
            
            return RequestResult(
                user_id=user_id,
                success=success,
                status_code=response.status_code,
                response_time_ms=elapsed_ms,
                message=message,
                token=token
            )
            
        except requests.exceptions.RequestException as e:
            elapsed_ms = (time.perf_counter() - start_time) * 1000
            return RequestResult(
                user_id=user_id,
                success=False,
                status_code=0,
                response_time_ms=elapsed_ms,
                message=str(e),
                token=token
            )


# ==================== 测试执行器 ====================
class ConcurrencyTester:
    """高并发测试执行器"""
    
    def __init__(self, base_url: str, task_id: int, user_count: int, tokens: List[str] = None):
        self.client = GrabTaskClient(base_url)
        self.task_id = task_id
        self.user_count = user_count
        self.tokens = tokens or TokenGenerator.generate_mock_tokens(user_count)
        self.stats = TestStatistics()
    
    def _make_request(self, user_index: int) -> RequestResult:
        """发起单个请求"""
        user_id = user_index + 1  # 用户ID从1开始
        token = TokenGenerator.get_token_for_user(user_index, self.tokens)
        
        result = self.client.grab_task(self.task_id, user_id, token)
        self.stats.add_result(result)
        
        return result
    
    def run_threaded(self) -> TestStatistics:
        """使用线程池执行并发测试"""
        print(f"\n🚀 开始高并发测试")
        print(f"   - 并发用户数: {self.user_count}")
        print(f"   - 目标任务ID: {self.task_id}")
        print(f"   - 接口地址: {self.client.base_url}/task/{self.task_id}/grab")
        print("-" * 60)
        
        start_time = time.perf_counter()
        
        # 使用线程池并发执行
        with ThreadPoolExecutor(max_workers=self.user_count) as executor:
            # 提交所有任务
            futures = {
                executor.submit(self._make_request, i): i 
                for i in range(self.user_count)
            }
            
            # 等待所有任务完成并收集结果
            completed = 0
            for future in as_completed(futures):
                completed += 1
                result = future.result()
                
                # 打印进度（每100个）
                if completed % 100 == 0 or completed == self.user_count:
                    print(f"   进度: {completed}/{self.user_count} ({completed*100//self.user_count}%)")
        
        self.stats.total_time_ms = (time.perf_counter() - start_time) * 1000
        
        return self.stats


# ==================== 异步版本 (可选) ====================
async def run_async_test(base_url: str, task_id: int, user_count: int, tokens: List[str] = None):
    """
    使用 asyncio + aiohttp 的异步版本
    性能更好，但需要额外安装 aiohttp
    
    使用方法:
      import asyncio
      asyncio.run(run_async_test(...))
    """
    try:
        import aiohttp
    except ImportError:
        print("❌ 需要安装 aiohttp: pip install aiohttp")
        return None
    
    tokens = tokens or TokenGenerator.generate_mock_tokens(user_count)
    stats = TestStatistics()
    
    async def fetch(session, user_index):
        user_id = user_index + 1
        token = tokens[user_index] if user_index < len(tokens) else f"test_token_{user_index}"
        
        url = f"{base_url.rstrip('/')}/task/{task_id}/grab"
        headers = {
            "Authorization": f"Bearer {token}",
            "X-User-Id": str(user_id),
            "Content-Type": "application/json"
        }
        
        start = time.perf_counter()
        try:
            async with session.post(url, headers=headers) as response:
                elapsed_ms = (time.perf_counter() - start) * 1000
                data = await response.json()
                
                result = RequestResult(
                    user_id=user_id,
                    success=data.get("success", False),
                    status_code=response.status,
                    response_time_ms=elapsed_ms,
                    message=data.get("message", ""),
                    token=token
                )
                stats.add_result(result)
                return result
        except Exception as e:
            elapsed_ms = (time.perf_counter() - start) * 1000
            result = RequestResult(
                user_id=user_id,
                success=False,
                status_code=0,
                response_time_ms=elapsed_ms,
                message=str(e),
                token=token
            )
            stats.add_result(result)
            return result
    
    print(f"\n🚀 开始异步高并发测试 (asyncio + aiohttp)")
    print(f"   - 并发用户数: {user_count}")
    print(f"   - 目标任务ID: {task_id}")
    print("-" * 60)
    
    start_time = time.perf_counter()
    
    connector = aiohttp.TCPConnector(limit=user_count)
    async with aiohttp.ClientSession(connector=connector) as session:
        tasks = [fetch(session, i) for i in range(user_count)]
        await asyncio.gather(*tasks)
    
    stats.total_time_ms = (time.perf_counter() - start_time) * 1000
    
    return stats


# ==================== 结果打印 ====================
def print_results(stats: TestStatistics):
    """打印测试结果"""
    summary = stats.summary()
    
    print("\n" + "=" * 60)
    print("📊 测试结果统计")
    print("=" * 60)
    
    for key, value in summary.items():
        print(f"   {key}: {value}")
    
    print("=" * 60)
    
    # 超卖检测提示
    if summary["抢单成功数"] > 1:
        print(f"\n⚠️  警告: 检测到 {summary['抢单成功数']} 个请求返回抢单成功！")
        print("   如果该任务只有1个名额，则可能存在超卖问题！")
        print("   请检查:")
        print("   1. 数据库中该任务的 hunter_id 字段")
        print("   2. 数据库中是否有多条 status=1 的记录")
        print("   3. Redis 中 task:status:{taskId} 的值")
    elif summary["抢单成功数"] == 1:
        print(f"\n✅ 完美！只有 1 个请求抢单成功，分布式锁生效！")
    else:
        print(f"\n⚪ 没有请求抢单成功，可能任务状态不是待抢状态")
    
    print()


# ==================== 主入口 ====================
def main():
    parser = argparse.ArgumentParser(
        description="🔥 高并发抢单测试脚本",
        formatter_class=argparse.RawDescriptionHelpFormatter,
        epilog="""
示例:
  # 基础测试 (500并发抢任务1001)
  python high-concurrency-test.py --users 500 --task_id 1001
  
  # 自定义服务地址
  python high-concurrency-test.py --base_url http://192.168.1.100:8082 --users 200 --task_id 1001
  
  # 使用异步模式 (需要 aiohttp)
  python high-concurrency-test.py --users 500 --task_id 1001 --async
  
准备工作:
  1. 确保目标任务存在且状态为 0 (待抢)
  2. 确保 Redis 中该任务状态已预热
  3. 如果使用真实 Token，需要预先获取并配置
        """
    )
    
    parser.add_argument(
        "--base_url", "-u",
        type=str,
        default=DEFAULT_BASE_URL,
        help=f"后端服务地址 (默认: {DEFAULT_BASE_URL})"
    )
    parser.add_argument(
        "--users", "-n",
        type=int,
        default=DEFAULT_CONCURRENT_USERS,
        help=f"并发用户数 (默认: {DEFAULT_CONCURRENT_USERS})"
    )
    parser.add_argument(
        "--task_id", "-t",
        type=int,
        default=DEFAULT_TASK_ID,
        help=f"目标任务ID (默认: {DEFAULT_TASK_ID})"
    )
    parser.add_argument(
        "--async", "-a",
        action="store_true",
        dest="use_async",
        help="使用 asyncio 异步模式 (需要 aiohttp)"
    )
    parser.add_argument(
        "--tokens", "-k",
        type=str,
        help="Token 列表文件路径 (每行一个Token)"
    )
    parser.add_argument(
        "--reset", "-r",
        action="store_true",
        default=True,
        help="测试前重置任务 Redis 状态 (默认: True)"
    )
    parser.add_argument(
        "--no-reset",
        action="store_false",
        dest="reset",
        help="不重置任务 Redis 状态"
    )
    
    args = parser.parse_args()
    
    # 加载 Token 列表 (如果提供)
    tokens = []
    if args.tokens:
        try:
            with open(args.tokens, 'r') as f:
                tokens = [line.strip() for line in f if line.strip()]
            print(f"📂 已加载 {len(tokens)} 个 Token")
        except FileNotFoundError:
            print(f"⚠️  Token 文件不存在: {args.tokens}，将使用模拟 Token")
    
    # 测试前重置 Redis 状态
    if args.reset:
        print(f"\n🔄 正在重置任务 {args.task_id} 的 Redis 状态...")
        if not reset_task_status(args.base_url, args.task_id):
            print("   ⚠️ 无法重置状态，但仍将继续测试")
        time.sleep(0.1)  # 短暂等待确保 Redis 写入完成
    
    # 运行测试
    if args.use_async:
        import asyncio
        stats = asyncio.run(run_async_test(
            args.base_url,
            args.task_id,
            args.users,
            tokens if tokens else None
        ))
    else:
        tester = ConcurrencyTester(
            args.base_url,
            args.task_id,
            args.users,
            tokens if tokens else None
        )
        stats = tester.run_threaded()
    
    if stats:
        print_results(stats)
    else:
        print("❌ 测试失败")
        sys.exit(1)


if __name__ == "__main__":
    main()
