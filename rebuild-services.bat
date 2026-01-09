@echo off
echo =========================================
echo   重新编译所有修改过的服务
echo =========================================
echo.
echo 修复内容：
echo   1. user-service: 新用户注册送100元初始余额
echo   2. order-service: 增强充值接口
echo.

cd /d %~dp0

echo =========================================
echo [1/2] 正在编译 user-service...
echo =========================================
cd user-service
call mvnw.cmd clean compile -DskipTests -q
if errorlevel 1 (
    echo.
    echo ❌ user-service 编译失败！
    pause
    exit /b 1
)
echo ✅ user-service 编译成功！
cd ..

echo.
echo =========================================
echo [2/2] 正在编译 order-service...
echo =========================================
cd order-service
call mvnw.cmd clean compile -DskipTests -q
if errorlevel 1 (
    echo.
    echo ❌ order-service 编译失败！
    pause
    exit /b 1
)
echo ✅ order-service 编译成功！
cd ..

echo.
echo =========================================
echo   ✅ 所有服务编译成功！
echo =========================================
echo.
echo 请重启以下服务以使修改生效：
echo   - bounty-user (用户服务)
echo   - bounty-wallet (订单/钱包服务)
echo.
echo 或者直接运行:
echo   npm run test:full
echo.
pause
