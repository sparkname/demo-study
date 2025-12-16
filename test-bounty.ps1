# Uni-Bounty 校园众包平台测试脚本
# 使用方法: .\test-bounty.ps1

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  Uni-Bounty 校园众包平台 测试脚本" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

$baseUrl = "http://localhost:8080"

# 1. 用户登录 (学生账号 2021001)
Write-Host "`n[1] 学生登录..." -ForegroundColor Yellow
try {
    $loginResponse = Invoke-WebRequest -Uri "$baseUrl/user/login?username=2021001&password=123456" -Method POST -UseBasicParsing
    $loginData = $loginResponse.Content | ConvertFrom-Json

    if ($loginData.code -eq 200) {
        $token = $loginData.data.tokenInfo.tokenValue
        Write-Host "✓ 登录成功！" -ForegroundColor Green
        Write-Host "  Token: $token" -ForegroundColor Gray
        Write-Host "  用户: $($loginData.data.userInfo.username)" -ForegroundColor Gray
        Write-Host "  余额: ¥$($loginData.data.userInfo.balance)" -ForegroundColor Gray
    } else {
        Write-Host "✗ 登录失败: $($loginData.msg)" -ForegroundColor Red
        exit
    }
} catch {
    Write-Host "✗ 登录请求失败: $_" -ForegroundColor Red
    exit
}

# 2. 查询待抢任务列表
Write-Host "`n[2] 查询待抢任务列表..." -ForegroundColor Yellow
try {
    $tasksResponse = Invoke-WebRequest -Uri "$baseUrl/task/waiting" -UseBasicParsing
    $tasksData = $tasksResponse.Content | ConvertFrom-Json

    Write-Host "✓ 查询成功！" -ForegroundColor Green
    Write-Host "  共 $($tasksData.total) 个待抢任务" -ForegroundColor Gray
    
    if ($tasksData.data -and $tasksData.data.Count -gt 0) {
        foreach ($task in $tasksData.data) {
            $statusText = switch ($task.status) {
                0 { "待抢单" }
                1 { "进行中" }
                2 { "待验收" }
                3 { "已完成" }
                4 { "已取消" }
                default { "未知" }
            }
            Write-Host "  [ID:$($task.id)] $($task.title) - ¥$($task.bounty) - $statusText" -ForegroundColor Gray
        }
    } else {
        Write-Host "  暂无待抢任务" -ForegroundColor Gray
    }
} catch {
    Write-Host "✗ 查询失败: $_" -ForegroundColor Red
}

# 3. 用另一个账号登录并尝试抢单
Write-Host "`n[3] 切换到另一个学生账号 (2021002) 并尝试抢单..." -ForegroundColor Yellow
try {
    $loginResponse2 = Invoke-WebRequest -Uri "$baseUrl/user/login?username=2021002&password=123456" -Method POST -UseBasicParsing
    $loginData2 = $loginResponse2.Content | ConvertFrom-Json

    if ($loginData2.code -eq 200) {
        $token2 = $loginData2.data.tokenInfo.tokenValue
        Write-Host "✓ 用户 2021002 登录成功！Token: $token2" -ForegroundColor Green
        
        # 尝试抢第一个任务
        if ($tasksData.data -and $tasksData.data.Count -gt 0) {
            $taskId = $tasksData.data[0].id
            Write-Host "  尝试抢单 (任务ID: $taskId)..." -ForegroundColor Yellow
            
            $grabResponse = Invoke-WebRequest -Uri "$baseUrl/task/$taskId/grab" `
                -Method POST `
                -Headers @{ "satoken" = $token2 } `
                -UseBasicParsing
            
            $grabData = $grabResponse.Content | ConvertFrom-Json
            
            if ($grabData.success -eq $true) {
                Write-Host "✓ 抢单成功！" -ForegroundColor Green
            } else {
                Write-Host "⚠ 抢单结果: $($grabData.message)" -ForegroundColor Yellow
            }
        } else {
            Write-Host "  跳过抢单 (无待抢任务)" -ForegroundColor Gray
        }
    }
} catch {
    Write-Host "✗ 抢单失败: $_" -ForegroundColor Red
}

# 4. 再次查询任务列表，确认状态变化
Write-Host "`n[4] 再次查询任务状态..." -ForegroundColor Yellow
try {
    $tasksResponse2 = Invoke-WebRequest -Uri "$baseUrl/task/waiting" -UseBasicParsing
    $tasksData2 = $tasksResponse2.Content | ConvertFrom-Json

    Write-Host "✓ 当前待抢任务数: $($tasksData2.total)" -ForegroundColor Green
} catch {
    Write-Host "✗ 查询失败: $_" -ForegroundColor Red
}

Write-Host "`n========================================" -ForegroundColor Cyan
Write-Host "  测试完成！" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "`n提示: 请重启 gateway-service 和 stock-service 后再运行此脚本" -ForegroundColor Yellow
