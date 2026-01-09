#!/bin/bash
#
# 🔥 超卖测试脚本 (Shell + curl 版本)
#
# 功能:
#   模拟指定数量的并发用户同时请求抢单接口，检测是否存在超卖问题
#
# 使用方法:
#   chmod +x oversell-test.sh
#   ./oversell-test.sh [并发数] [任务ID] [服务地址]
#
# 示例:
#   ./oversell-test.sh 200 1001 http://localhost:8082
#
# 依赖: curl, parallel (可选，用于真正的并行请求)
#

# ==================== 配置参数 ====================
CONCURRENT_USERS=${1:-200}
TASK_ID=${2:-1001}
BASE_URL=${3:-"http://localhost:8082"}

# 临时目录存储响应
TEMP_DIR="/tmp/oversell_test_$$"
mkdir -p "$TEMP_DIR"

# 统计计数
SUCCESS_COUNT=0
FAIL_COUNT=0
RATE_LIMITED_COUNT=0
ERROR_COUNT=0

# ==================== 清理函数 ====================
cleanup() {
    rm -rf "$TEMP_DIR"
}
trap cleanup EXIT

# ==================== 发送请求函数 ====================
send_grab_request() {
    local user_id=$1
    local token="test_user_token_${user_id}"
    local url="${BASE_URL}/task/${TASK_ID}/grab"
    local output_file="${TEMP_DIR}/response_${user_id}.json"
    
    # 发送请求
    http_code=$(curl -s -w "%{http_code}" -o "$output_file" \
        -X POST "$url" \
        -H "Authorization: Bearer $token" \
        -H "X-User-Id: $user_id" \
        -H "Content-Type: application/json" \
        --connect-timeout 30 \
        --max-time 60)
    
    echo "${user_id}:${http_code}" >> "${TEMP_DIR}/http_codes.txt"
}

# ==================== 主测试逻辑 ====================
echo "╔════════════════════════════════════════════════════════╗"
echo "║          🔥 超卖测试脚本 (Shell 版本)                  ║"
echo "╚════════════════════════════════════════════════════════╝"
echo ""
echo "测试参数:"
echo "  - 并发用户数: $CONCURRENT_USERS"
echo "  - 任务ID: $TASK_ID"
echo "  - 服务地址: $BASE_URL"
echo ""

# 检查任务状态
echo "📋 正在检查任务初始状态..."
initial_status=$(curl -s "${BASE_URL}/task/${TASK_ID}")
echo "   任务详情: $initial_status"
echo ""

# 开始时间
START_TIME=$(date +%s%3N)

echo "🚀 开始发送 $CONCURRENT_USERS 个并发请求..."

# 使用 & 发送后台请求实现并发
for i in $(seq 1 $CONCURRENT_USERS); do
    send_grab_request $i &
    
    # 每50个显示进度
    if [ $((i % 50)) -eq 0 ]; then
        echo "   已提交: $i / $CONCURRENT_USERS"
    fi
done

# 等待所有后台任务完成
echo "⏳ 等待所有请求完成..."
wait

# 结束时间
END_TIME=$(date +%s%3N)
TOTAL_TIME=$((END_TIME - START_TIME))

echo ""
echo "=" | tr '=' '=%.0s' | head -c 60 && echo ""
echo "📊 测试结果统计"
echo "=" | tr '=' '=%.0s' | head -c 60 && echo ""

# 统计 HTTP 状态码
if [ -f "${TEMP_DIR}/http_codes.txt" ]; then
    # 统计各状态码数量
    HTTP_200_COUNT=$(grep -c ":200" "${TEMP_DIR}/http_codes.txt" 2>/dev/null || echo "0")
    HTTP_429_COUNT=$(grep -c ":429" "${TEMP_DIR}/http_codes.txt" 2>/dev/null || echo "0")
    HTTP_OTHER_COUNT=$(grep -v -E ":200|:429" "${TEMP_DIR}/http_codes.txt" | wc -l)
fi

# 分析响应内容
for file in "$TEMP_DIR"/response_*.json; do
    [ -f "$file" ] || continue
    
    if grep -q '"success":true\|"success": true' "$file"; then
        SUCCESS_COUNT=$((SUCCESS_COUNT + 1))
        echo "✅ 抢单成功: $(basename $file)"
        cat "$file"
        echo ""
    fi
done

# 计算失败数（非成功即失败）
FAIL_COUNT=$((CONCURRENT_USERS - SUCCESS_COUNT - HTTP_429_COUNT - HTTP_OTHER_COUNT))

echo ""
echo "统计结果:"
echo "  - 总请求数: $CONCURRENT_USERS"
echo "  - 抢单成功数: $SUCCESS_COUNT"
echo "  - 抢单失败数: $FAIL_COUNT"
echo "  - 被限流数 (HTTP 429): $HTTP_429_COUNT"
echo "  - 其他错误: $HTTP_OTHER_COUNT"
echo "  - 总耗时: ${TOTAL_TIME}ms"
echo ""

# 超卖判断
if [ "$SUCCESS_COUNT" -gt 1 ]; then
    echo "⚠️  警告: 检测到 $SUCCESS_COUNT 个请求返回抢单成功！"
    echo "   如果该任务只有1个名额，则存在超卖问题！"
    echo ""
    echo "排查步骤:"
    echo "  1. 检查数据库:"
    echo "     SELECT id, status, hunter_id, update_time FROM task WHERE id = $TASK_ID;"
    echo ""
    echo "  2. 检查 Redis:"
    echo "     GET task:status:$TASK_ID"
    echo "     GET task:hunter:$TASK_ID"
    echo ""
    echo "  3. 检查是否有多条抢单记录 (如果有单独的抢单表):"
    echo "     SELECT * FROM task_grab_log WHERE task_id = $TASK_ID;"
elif [ "$SUCCESS_COUNT" -eq 1 ]; then
    echo "✅ 完美！只有 1 个请求抢单成功，分布式锁/原子操作有效！"
else
    echo "⚪ 没有请求抢单成功"
    echo "   可能原因:"
    echo "   1. 任务状态不是待抢状态(0)"
    echo "   2. 任务不存在"
    echo "   3. 服务不可用"
fi

echo ""
echo "=" | tr '=' '=%.0s' | head -c 60 && echo ""
