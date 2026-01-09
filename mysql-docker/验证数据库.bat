@echo off
chcp 65001 >nul
echo ========================================
echo   数据库验证工具
echo ========================================
echo.

echo [1] 检查容器状态...
docker ps | findstr mysql-service
if %errorlevel% neq 0 (
    echo ❌ MySQL容器未运行！
    echo 请先执行：docker-compose up -d mysql
    pause
    exit /b 1
)
echo ✅ MySQL容器正在运行

echo.
echo [2] 检查数据库和表...
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SHOW TABLES;" > tables.txt 2>&1
type tables.txt
echo.

echo [3] 检查用户数据...
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT COUNT(*) as user_count FROM user;"
echo.

echo [4] 检查任务数据...
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT COUNT(*) as task_count FROM task;"
echo.

echo [5] 检查消息数据...
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT COUNT(*) as message_count FROM message;"
echo.

echo [6] 检查私聊消息...
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT COUNT(*) as private_message_count FROM private_message;"
echo.

echo [7] 检查评价数据...
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT COUNT(*) as review_count FROM task_review;"
echo.

echo [8] 检查钱包交易...
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT COUNT(*) as transaction_count FROM wallet_transaction;"
echo.

echo ========================================
echo   验证完成！
echo ========================================
echo.
echo 期望结果：
echo - 用户数: 5
echo - 任务数: 8
echo - 消息数: 7
echo - 私聊消息: 3
echo - 评价数: 2
echo - 钱包交易: 4
echo.

del tables.txt 2>nul
pause
