@echo off
chcp 65001 >nul
echo ========================================
echo   Uni-Bounty 数据库重新初始化工具
echo ========================================
echo.

echo [步骤1] 停止并删除现有的MySQL容器...
docker-compose down

echo.
echo [步骤2] 清理旧的数据文件（保留备份）...
if exist "data" (
    if exist "data_backup" (
        echo 删除旧的备份文件夹...
        rmdir /s /q data_backup
    )
    echo 创建数据备份...
    move data data_backup
    echo 旧数据已备份到 data_backup 文件夹
)

echo.
echo [步骤3] 重新启动MySQL容器（将自动执行 init.sql）...
docker-compose up -d mysql

echo.
echo [步骤4] 等待MySQL启动完成（约30秒）...
timeout /t 30 /nobreak

echo.
echo [步骤5] 验证数据库初始化状态...
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SHOW TABLES;"

echo.
echo ========================================
echo   ✅ 数据库重新初始化完成！
echo ========================================
echo.
echo 如需查看详细日志，请执行：
echo   docker logs mysql-service
echo.
echo 如需进入MySQL命令行，请执行：
echo   docker exec -it mysql-service mysql -uroot -proot bounty_db
echo.
pause
