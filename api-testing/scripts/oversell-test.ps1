# ==================== 高并发超卖测试脚本 (PowerShell 版本) ====================
#
# 🔥 功能: 模拟并发用户同时请求抢单接口，检测是否存在超卖问题
#
# 使用方法:
#   .\oversell-test.ps1 -ConcurrentUsers 200 -TaskId 1001 -BaseUrl "http://localhost:8082"
#
# 示例:
#   .\oversell-test.ps1 -ConcurrentUsers 200 -TaskId 1001
#

param(
    [int]$ConcurrentUsers = 200,
    [long]$TaskId = 1001,
    [string]$BaseUrl = "http://localhost:8082"
)

# 统计变量
$script:SuccessCount = 0
$script:FailCount = 0
$script:RateLimitedCount = 0
$script:ErrorCount = 0
$script:SuccessfulUsers = @()
$script:ResponseTimes = @()

Write-Host ""
Write-Host "=".PadRight(60, '=') -ForegroundColor Cyan
Write-Host "        🔥 高并发超卖测试工具 (PowerShell 版本)        " -ForegroundColor Yellow
Write-Host "=".PadRight(60, '=') -ForegroundColor Cyan
Write-Host ""
Write-Host "测试参数:" -ForegroundColor White
Write-Host "  - 并发用户数: $ConcurrentUsers" -ForegroundColor Gray
Write-Host "  - 任务ID: $TaskId" -ForegroundColor Gray
Write-Host "  - 服务地址: $BaseUrl" -ForegroundColor Gray
Write-Host ""

# 检查任务初始状态
Write-Host "📋 正在检查任务初始状态..." -ForegroundColor White
try {
    $taskDetail = Invoke-RestMethod -Uri "$BaseUrl/task/$TaskId" -Method Get -ErrorAction SilentlyContinue
    Write-Host "   任务状态: status=$($taskDetail.status), hunter_id=$($taskDetail.hunterId)" -ForegroundColor Gray
} catch {
    Write-Host "   ⚠️ 无法获取任务详情: $_" -ForegroundColor Yellow
}
Write-Host ""

# 创建线程安全的计数器
$successCounter = [System.Threading.Interlocked]
$results = [System.Collections.Concurrent.ConcurrentBag[PSCustomObject]]::new()

# 定义请求脚本块
$grabTaskScript = {
    param($UserId, $TaskId, $BaseUrl)
    
    $token = "test_user_token_$UserId"
    $url = "$BaseUrl/task/$TaskId/grab"
    
    $headers = @{
        "Authorization" = "Bearer $token"
        "X-User-Id" = "$UserId"
        "Content-Type" = "application/json"
    }
    
    $startTime = Get-Date
    
    try {
        $response = Invoke-RestMethod -Uri $url -Method Post -Headers $headers -TimeoutSec 30 -ErrorAction Stop
        $endTime = Get-Date
        $elapsedMs = ($endTime - $startTime).TotalMilliseconds
        
        return [PSCustomObject]@{
            UserId = $UserId
            Success = $response.success
            Message = $response.message
            StatusCode = 200
            ResponseTimeMs = [math]::Round($elapsedMs, 2)
        }
    }
    catch {
        $endTime = Get-Date
        $elapsedMs = ($endTime - $startTime).TotalMilliseconds
        
        $statusCode = 0
        if ($_.Exception.Response) {
            $statusCode = [int]$_.Exception.Response.StatusCode
        }
        
        return [PSCustomObject]@{
            UserId = $UserId
            Success = $false
            Message = $_.Exception.Message
            StatusCode = $statusCode
            ResponseTimeMs = [math]::Round($elapsedMs, 2)
        }
    }
}

Write-Host "🚀 开始发送 $ConcurrentUsers 个并发请求..." -ForegroundColor Green

# 记录开始时间
$testStartTime = Get-Date

# 创建并发任务
$runspacePool = [runspacefactory]::CreateRunspacePool(1, [Math]::Min($ConcurrentUsers, 100))
$runspacePool.Open()

$jobs = @()

for ($i = 1; $i -le $ConcurrentUsers; $i++) {
    $powershell = [powershell]::Create().AddScript($grabTaskScript)
    $powershell.AddArgument($i)
    $powershell.AddArgument($TaskId)
    $powershell.AddArgument($BaseUrl)
    $powershell.RunspacePool = $runspacePool
    
    $jobs += [PSCustomObject]@{
        Pipe = $powershell
        Result = $powershell.BeginInvoke()
        UserId = $i
    }
    
    # 显示进度
    if ($i % 50 -eq 0) {
        Write-Host "   已提交: $i / $ConcurrentUsers" -ForegroundColor Gray
    }
}

Write-Host "⏳ 等待所有请求完成..." -ForegroundColor White

# 收集结果
$allResults = @()
foreach ($job in $jobs) {
    try {
        $result = $job.Pipe.EndInvoke($job.Result)
        if ($result) {
            $allResults += $result
        }
        $job.Pipe.Dispose()
    }
    catch {
        Write-Host "   ⚠️ 获取结果失败 (用户 $($job.UserId)): $_" -ForegroundColor Yellow
    }
}

$runspacePool.Close()
$runspacePool.Dispose()

# 记录结束时间
$testEndTime = Get-Date
$totalTimeMs = [math]::Round(($testEndTime - $testStartTime).TotalMilliseconds, 2)

Write-Host ""
Write-Host "=".PadRight(60, '=') -ForegroundColor Cyan
Write-Host "📊 测试结果统计" -ForegroundColor Yellow
Write-Host "=".PadRight(60, '=') -ForegroundColor Cyan

# 统计结果
$successResults = $allResults | Where-Object { $_.Success -eq $true }
$failResults = $allResults | Where-Object { $_.Success -eq $false -and $_.StatusCode -ne 429 }
$rateLimitedResults = $allResults | Where-Object { $_.StatusCode -eq 429 }
$errorResults = $allResults | Where-Object { $_.StatusCode -eq 0 }

$successCount = ($successResults | Measure-Object).Count
$failCount = ($failResults | Measure-Object).Count
$rateLimitedCount = ($rateLimitedResults | Measure-Object).Count
$errorCount = ($errorResults | Measure-Object).Count

$responseTimes = $allResults | ForEach-Object { $_.ResponseTimeMs } | Sort-Object
$avgTime = if ($responseTimes.Count -gt 0) { [math]::Round(($responseTimes | Measure-Object -Average).Average, 2) } else { 0 }
$maxTime = if ($responseTimes.Count -gt 0) { ($responseTimes | Measure-Object -Maximum).Maximum } else { 0 }
$minTime = if ($responseTimes.Count -gt 0) { ($responseTimes | Measure-Object -Minimum).Minimum } else { 0 }

# 计算百分位数
function Get-Percentile($data, $percentile) {
    if ($data.Count -eq 0) { return 0 }
    $index = [math]::Ceiling($percentile / 100 * $data.Count) - 1
    $index = [math]::Max(0, [math]::Min($index, $data.Count - 1))
    return $data[$index]
}

$p50 = Get-Percentile $responseTimes 50
$p95 = Get-Percentile $responseTimes 95
$p99 = Get-Percentile $responseTimes 99

Write-Host ""
Write-Host "   总请求数: $($allResults.Count)" -ForegroundColor White
Write-Host "   抢单成功数: $successCount" -ForegroundColor $(if ($successCount -gt 1) { "Red" } elseif ($successCount -eq 1) { "Green" } else { "Yellow" })
Write-Host "   抢单失败数 (已被抢走): $failCount" -ForegroundColor White
Write-Host "   被限流数 (HTTP 429): $rateLimitedCount" -ForegroundColor Magenta
Write-Host "   网络/错误数: $errorCount" -ForegroundColor Red
Write-Host ""
Write-Host "   总耗时 (ms): $totalTimeMs" -ForegroundColor White
Write-Host "   平均响应时间 (ms): $avgTime" -ForegroundColor White
Write-Host "   P50 响应时间 (ms): $p50" -ForegroundColor White
Write-Host "   P95 响应时间 (ms): $p95" -ForegroundColor White
Write-Host "   P99 响应时间 (ms): $p99" -ForegroundColor White
Write-Host "   最大响应时间 (ms): $maxTime" -ForegroundColor White
Write-Host "   最小响应时间 (ms): $minTime" -ForegroundColor White

if ($totalTimeMs -gt 0) {
    $qps = [math]::Round($allResults.Count * 1000 / $totalTimeMs, 2)
    Write-Host "   QPS: $qps" -ForegroundColor Cyan
}

Write-Host ""
Write-Host "=".PadRight(60, '=') -ForegroundColor Cyan

# 超卖判断
if ($successCount -gt 1) {
    Write-Host ""
    Write-Host "⚠️  警告: 检测到 $successCount 个请求返回抢单成功！" -ForegroundColor Red
    Write-Host "   如果该任务只有1个名额，则存在超卖问题！" -ForegroundColor Red
    Write-Host ""
    Write-Host "   成功用户列表:" -ForegroundColor Yellow
    $successResults | ForEach-Object {
        Write-Host "     - 用户 $($_.UserId): $($_.Message)" -ForegroundColor Yellow
    }
    Write-Host ""
    Write-Host "📋 排查步骤:" -ForegroundColor White
    Write-Host "   1. 检查数据库:" -ForegroundColor Gray
    Write-Host "      SELECT id, status, hunter_id, update_time FROM task WHERE id = $TaskId;" -ForegroundColor DarkGray
    Write-Host ""
    Write-Host "   2. 检查 Redis:" -ForegroundColor Gray
    Write-Host "      GET task:status:$TaskId" -ForegroundColor DarkGray
    Write-Host "      GET task:hunter:$TaskId" -ForegroundColor DarkGray
    Write-Host ""
    Write-Host "   3. 检查任务状态日志:" -ForegroundColor Gray
    Write-Host "      SELECT * FROM task_status_log WHERE task_id = $TaskId ORDER BY create_time DESC;" -ForegroundColor DarkGray
}
elseif ($successCount -eq 1) {
    Write-Host ""
    Write-Host "✅ 完美！只有 1 个请求抢单成功，分布式锁/原子操作有效！" -ForegroundColor Green
    Write-Host ""
    $successUser = $successResults | Select-Object -First 1
    Write-Host "   成功用户: $($successUser.UserId)" -ForegroundColor Cyan
    Write-Host "   响应时间: $($successUser.ResponseTimeMs)ms" -ForegroundColor Cyan
}
else {
    Write-Host ""
    Write-Host "⚪ 没有请求抢单成功" -ForegroundColor Yellow
    Write-Host "   可能原因:" -ForegroundColor Gray
    Write-Host "   1. 任务状态不是待抢状态(0)" -ForegroundColor Gray
    Write-Host "   2. 任务不存在" -ForegroundColor Gray
    Write-Host "   3. 服务不可用" -ForegroundColor Gray
}

Write-Host ""

# 返回结果对象 (可用于脚本链式调用)
return [PSCustomObject]@{
    TotalRequests = $allResults.Count
    SuccessCount = $successCount
    FailCount = $failCount
    RateLimitedCount = $rateLimitedCount
    ErrorCount = $errorCount
    TotalTimeMs = $totalTimeMs
    AvgResponseTimeMs = $avgTime
    IsOversell = $successCount -gt 1
}
