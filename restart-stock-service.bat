@echo off
echo =========================================
echo   重新编译并启动 stock-service
echo =========================================

cd /d %~dp0\stock-service

echo.
echo [1/2] 正在编译 stock-service...
echo.

call mvnw.cmd clean compile -DskipTests -q

if errorlevel 1 (
    echo.
    echo ❌ 编译失败！请检查错误信息
    pause
    exit /b 1
)

echo.
echo ✅ 编译成功！
echo.
echo [2/2] 正在启动 stock-service...
echo.

call mvnw.cmd spring-boot:run

pause
