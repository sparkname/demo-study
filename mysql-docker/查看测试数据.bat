@echo off
chcp 65001 >nul
echo ========================================
echo   查看测试数据详情
echo ========================================
echo.

echo ========== 用户列表 ==========
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT id, username, nickname, balance, frozen_balance, avatar FROM user;"
echo.

echo ========== 任务列表 ==========
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT id, title, category, bounty, status, publisher_id, hunter_id FROM task;"
echo.

echo ========== 消息列表 ==========
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT id, user_id, type, title, is_read FROM message;"
echo.

echo ========== 私聊消息 ==========
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT id, from_user_id, to_user_id, content, task_id FROM private_message;"
echo.

echo ========== 任务评价 ==========
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT id, task_id, reviewer_id, target_id, score, content FROM task_review;"
echo.

echo ========== 钱包交易 ==========
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT id, user_id, amount, type, description FROM wallet_transaction;"
echo.

echo ========== 任务状态日志 ==========
docker exec -it mysql-service mysql -uroot -proot -e "USE bounty_db; SELECT id, task_id, from_status, to_status, operator_id, operator_type FROM task_status_log;"
echo.

pause
