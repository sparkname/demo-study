# Uni-Bounty API 测试脚本
# PowerShell 版本

param(
    [string]$Type = "health",
    [string]$Env = "dev"
)

Write-Host ""
Write-Host "╔═══════════════════════════════════════════════════════════╗" -ForegroundColor Cyan
Write-Host "║                                                           ║" -ForegroundColor Cyan
Write-Host "║      Uni-Bounty API 测试工具                              ║" -ForegroundColor Cyan
Write-Host "║                                                           ║" -ForegroundColor Cyan
Write-Host "╚═══════════════════════════════════════════════════════════╝" -ForegroundColor Cyan
Write-Host ""

# 检查 Node.js 是否安装
$nodeVersion = node --version 2>$null
if (-not $nodeVersion) {
    Write-Host "❌ 错误: 未检测到 Node.js，请先安装 Node.js" -ForegroundColor Red
    Write-Host "   下载地址: https://nodejs.org/" -ForegroundColor Yellow
    exit 1
}

Write-Host "✓ Node.js 版本: $nodeVersion" -ForegroundColor Green

# 检查依赖是否安装
if (-not (Test-Path "node_modules")) {
    Write-Host ""
    Write-Host "📦 正在安装依赖..." -ForegroundColor Yellow
    npm install
    
    if ($LASTEXITCODE -ne 0) {
        Write-Host "❌ 依赖安装失败" -ForegroundColor Red
        exit 1
    }
    
    Write-Host "✓ 依赖安装完成" -ForegroundColor Green
}

Write-Host ""

# 根据参数执行不同的测试
switch ($Type) {
    "health" {
        Write-Host "🏥 执行健康检查..." -ForegroundColor Cyan
        Write-Host ""
        node api-health-check.js
    }
    "full" {
        Write-Host "🧪 执行完整测试 (环境: $Env)..." -ForegroundColor Cyan
        Write-Host ""
        node api-test.js --env=$Env
    }
    default {
        Write-Host "❌ 未知的测试类型: $Type" -ForegroundColor Red
        Write-Host ""
        Write-Host "使用方法:" -ForegroundColor Yellow
        Write-Host "  .\run-api-test.ps1 -Type health              # 快速健康检查" -ForegroundColor White
        Write-Host "  .\run-api-test.ps1 -Type full                # 完整测试(开发环境)" -ForegroundColor White
        Write-Host "  .\run-api-test.ps1 -Type full -Env test      # 完整测试(测试环境)" -ForegroundColor White
        Write-Host "  .\run-api-test.ps1 -Type full -Env prod      # 完整测试(生产环境)" -ForegroundColor White
        Write-Host ""
        exit 1
    }
}

$exitCode = $LASTEXITCODE

Write-Host ""

if ($exitCode -eq 0) {
    Write-Host "✓ 测试完成" -ForegroundColor Green
} else {
    Write-Host "✗ 测试失败" -ForegroundColor Red
}

Write-Host ""

exit $exitCode
