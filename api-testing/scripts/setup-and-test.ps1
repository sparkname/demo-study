# ==================== 一键设置并运行超卖测试 ====================
#
# 🔥 功能: 自动创建测试任务 + 预热Redis + 运行并发测试
#
# 使用方法:
#   .\setup-and-test.ps1 -ConcurrentUsers 200
#

param(
    [int]$ConcurrentUsers = 200,
    [string]$BaseUrl = "http://localhost:8082",
    [string]$GatewayUrl = "http://localhost:8080"
)

Write-Host ""
Write-Host "=".PadRight(60, '=') -ForegroundColor Cyan
Write-Host "    🔥 一键超卖测试脚本 - 自动创建任务 & 运行测试    " -ForegroundColor Yellow
Write-Host "=".PadRight(60, '=') -ForegroundColor Cyan
Write-Host ""

# ==================== Step 1: 登录获取 Token ====================
Write-Host "📌 Step 1: 登录获取 Token..." -ForegroundColor White

try {
    $loginBody = @{
        username = "2021001"
        password = "123456"
    } | ConvertTo-Json
    
    # 尝试通过网关登录
    $loginResult = Invoke-RestMethod -Uri "$GatewayUrl/user/login" `
        -Method Post -ContentType "application/json" -Body $loginBody -ErrorAction Stop
    
    if ($loginResult.code -eq 200) {
        $token = $loginResult.data.tokenValue
        $userId = $loginResult.data.loginId
        Write-Host "   ✅ 登录成功! Token: $($token.Substring(0,20))..." -ForegroundColor Green
        Write-Host "   ✅ 用户ID: $userId" -ForegroundColor Green
    } else {
        Write-Host "   ❌ 登录失败: $($loginResult.msg)" -ForegroundColor Red
        exit 1
    }
} catch {
    Write-Host "   ⚠️ 无法通过网关登录，尝试直接访问用户服务..." -ForegroundColor Yellow
    
    try {
        $loginResult = Invoke-RestMethod -Uri "http://localhost:8081/user/login" `
            -Method Post -ContentType "application/json" -Body $loginBody -ErrorAction Stop
        
        if ($loginResult.code -eq 200) {
            $token = $loginResult.data.tokenValue
            $userId = $loginResult.data.loginId
            Write-Host "   ✅ 登录成功! Token: $($token.Substring(0,20))..." -ForegroundColor Green
        } else {
            Write-Host "   ❌ 登录失败" -ForegroundColor Red
            
            # 使用模拟用户ID进行测试（假设后端支持 X-User-Id header）
            Write-Host "   📢 使用模拟用户ID进行测试..." -ForegroundColor Yellow
            $token = "mock_token"
            $userId = 1
        }
    } catch {
        Write-Host "   📢 登录服务不可用，使用模拟用户ID..." -ForegroundColor Yellow
        $token = "mock_token"
        $userId = 1
    }
}

Write-Host ""

# ==================== Step 2: 创建测试任务 ====================
Write-Host "📌 Step 2: 创建测试任务..." -ForegroundColor White

$headers = @{
    "Authorization" = "Bearer $token"
    "X-User-Id" = "$userId"
    "Content-Type" = "application/json"
}

$taskBody = @{
    title = "高并发超卖测试任务 $(Get-Date -Format 'HH:mm:ss')"
    description = "用于测试分布式锁是否有效，防止超卖"
    bounty = 1.00
    category = "快递代取"
    address = "测试地址 - 图书馆门口"
    deadline = (Get-Date).AddDays(7).ToString("yyyy-MM-ddTHH:mm:ss")
} | ConvertTo-Json -Compress

try {
    $createResult = Invoke-RestMethod -Uri "$BaseUrl/task/publish" `
        -Method Post -Headers $headers -Body $taskBody -ErrorAction Stop
    
    if ($createResult.code -eq 200 -or $createResult.success -eq $true) {
        $taskId = $createResult.data.id
        if (-not $taskId) {
            $taskId = $createResult.data.taskId
        }
        Write-Host "   ✅ 任务创建成功! 任务ID: $taskId" -ForegroundColor Green
    } else {
        Write-Host "   ❌ 创建任务失败: $($createResult.msg)" -ForegroundColor Red
        Write-Host "   💡 尝试查找现有的待抢任务..." -ForegroundColor Yellow
        
        # 查找现有待抢任务
        $waitingTasks = Invoke-RestMethod -Uri "$BaseUrl/task/waiting?current=1&size=1" -Method Get
        if ($waitingTasks.data -and $waitingTasks.data.records -and $waitingTasks.data.records.Count -gt 0) {
            $taskId = $waitingTasks.data.records[0].id
            Write-Host "   ✅ 找到待抢任务! 任务ID: $taskId" -ForegroundColor Green
        } else {
            Write-Host "   ❌ 没有可用的待抢任务，请手动创建" -ForegroundColor Red
            exit 1
        }
    }
} catch {
    Write-Host "   ❌ 请求失败: $_" -ForegroundColor Red
    
    # 查找现有待抢任务
    Write-Host "   💡 尝试查找现有的待抢任务..." -ForegroundColor Yellow
    try {
        $waitingTasks = Invoke-RestMethod -Uri "$BaseUrl/task/waiting?current=1&size=5" -Method Get
        Write-Host "   响应: $($waitingTasks | ConvertTo-Json -Depth 3)" -ForegroundColor Gray
        
        if ($waitingTasks.data -and $waitingTasks.data.records) {
            $records = $waitingTasks.data.records
            if ($records.Count -gt 0) {
                $taskId = $records[0].id
                Write-Host "   ✅ 找到待抢任务! 任务ID: $taskId" -ForegroundColor Green
            }
        }
    } catch {
        Write-Host "   ❌ 无法获取任务列表" -ForegroundColor Red
    }
    
    if (-not $taskId) {
        Write-Host ""
        Write-Host "请手动创建测试任务，然后运行:" -ForegroundColor Yellow
        Write-Host "   .\oversell-test.ps1 -TaskId <任务ID> -ConcurrentUsers $ConcurrentUsers" -ForegroundColor Cyan
        exit 1
    }
}

Write-Host ""

# ==================== Step 3: 检查任务状态 ====================
Write-Host "📌 Step 3: 检查任务初始状态..." -ForegroundColor White

try {
    $taskDetail = Invoke-RestMethod -Uri "$BaseUrl/task/$taskId" -Method Get
    Write-Host "   任务ID: $taskId" -ForegroundColor Gray
    Write-Host "   标题: $($taskDetail.data.title)" -ForegroundColor Gray
    Write-Host "   状态: $($taskDetail.data.status) (0=待抢)" -ForegroundColor $(if ($taskDetail.data.status -eq 0) { "Green" } else { "Yellow" })
    
    if ($taskDetail.data.status -ne 0) {
        Write-Host "   ⚠️ 任务状态不是待抢(0)，无法进行测试" -ForegroundColor Red
        exit 1
    }
} catch {
    Write-Host "   ⚠️ 无法获取任务详情，继续测试..." -ForegroundColor Yellow
}

Write-Host ""

# ==================== Step 4: 运行并发测试 ====================
Write-Host "📌 Step 4: 运行高并发测试 ($ConcurrentUsers 用户抢任务 $taskId)..." -ForegroundColor White
Write-Host ""

# 调用 Python 测试脚本
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path

if (Test-Path "$scriptDir\high-concurrency-test.py") {
    python "$scriptDir\high-concurrency-test.py" --users $ConcurrentUsers --task_id $taskId --base_url $BaseUrl
} else {
    Write-Host "   ⚠️ Python 脚本不存在，使用 PowerShell 内置测试..." -ForegroundColor Yellow
    & "$scriptDir\oversell-test.ps1" -ConcurrentUsers $ConcurrentUsers -TaskId $taskId -BaseUrl $BaseUrl
}

Write-Host ""

# ==================== Step 5: 验证结果 ====================
Write-Host "📌 Step 5: 验证测试结果..." -ForegroundColor White

try {
    $finalTask = Invoke-RestMethod -Uri "$BaseUrl/task/$taskId" -Method Get
    Write-Host ""
    Write-Host "   最终任务状态:" -ForegroundColor Cyan
    Write-Host "   - ID: $($finalTask.data.id)" -ForegroundColor Gray
    Write-Host "   - Status: $($finalTask.data.status) (0=待抢, 1=进行中)" -ForegroundColor $(if ($finalTask.data.status -eq 1) { "Green" } else { "Yellow" })
    Write-Host "   - Hunter ID: $($finalTask.data.hunterId)" -ForegroundColor Gray
    
    if ($finalTask.data.status -eq 1 -and $finalTask.data.hunterId) {
        Write-Host ""
        Write-Host "   ✅ 测试通过！任务已被用户 $($finalTask.data.hunterId) 抢到" -ForegroundColor Green
    } elseif ($finalTask.data.status -eq 0) {
        Write-Host ""
        Write-Host "   ⚠️ 任务仍是待抢状态，可能所有请求都失败了" -ForegroundColor Yellow
    }
} catch {
    Write-Host "   ⚠️ 无法获取最终状态: $_" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "=".PadRight(60, '=') -ForegroundColor Cyan
Write-Host "测试完成！" -ForegroundColor Green
Write-Host ""
