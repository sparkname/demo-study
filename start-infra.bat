@echo off
echo ========================================
echo    Uni-Bounty 校园众包平台 - 启动脚本
echo ========================================
echo.

echo [1/4] 检查 Docker 服务状态...
docker ps >nul 2>&1
if errorlevel 1 (
    echo ❌ Docker 未运行，请先启动 Docker Desktop
    pause
    exit /b 1
)
echo ✅ Docker 运行中

echo.
echo [2/4] 启动 MySQL + Seata...
cd mysql-docker
docker-compose up -d
cd ..

echo.
echo [3/4] 启动 RocketMQ + MinIO...
cd rocketmq-docker
docker-compose up -d
cd ..

echo.
echo [4/4] 等待服务就绪 (30秒)...
timeout /t 30

echo.
echo ========================================
echo    基础设施启动完成！
echo ========================================
echo.
echo 现在请按以下顺序启动 Java 服务:
echo   1. gateway-service  (端口 8080)
echo   2. user-service     (端口 8081)
echo   3. stock-service    (端口 8082)
echo   4. order-service    (端口 8083)
echo.
echo 或在 IDEA 中右键项目 Run All
echo ========================================
pause
