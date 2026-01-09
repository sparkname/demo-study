@echo off
echo ================================================
echo   启动 stock-service
echo ================================================
cd /d "%~dp0"

echo.
echo 正在启动服务...
echo.

call mvnw.cmd spring-boot:run 2>&1 | tee stock-service.log

pause
