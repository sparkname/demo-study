/**
 * Uni-Bounty API 快速健康检查脚本
 * 
 * 用途：快速检查主要API接口是否正常工作
 * 使用：node api-health-check.js
 */

const axios = require('axios');

const BASE_URL = 'http://localhost:8080';  // 注意：没有/api前缀
const TIMEOUT = 5000;

// 彩色日志
const log = {
  success: (msg) => console.log(`✅ ${msg}`),
  error: (msg) => console.log(`❌ ${msg}`),
  info: (msg) => console.log(`ℹ️  ${msg}`),
  warn: (msg) => console.log(`⚠️  ${msg}`)
};

const apiClient = axios.create({
  baseURL: BASE_URL,
  timeout: TIMEOUT,
  headers: { 'Content-Type': 'application/json' }
});

let token = '';
let stats = { total: 0, passed: 0, failed: 0 };

async function check(name, fn) {
  stats.total++;
  try {
    await fn();
    stats.passed++;
    log.success(name);
    return true;
  } catch (error) {
    stats.failed++;
    const msg = error.response?.data?.message || error.message;
    log.error(`${name} - ${msg}`);
    return false;
  }
}

async function main() {
  console.log('\n🏥 Uni-Bounty API 健康检查\n' + '='.repeat(50) + '\n');
  const startTime = Date.now();

  // 1. 登录
  await check('1️⃣  用户登录', async () => {
    const res = await apiClient.post('/auth/login', {
      phone: '13800138001',
      code: '123456'
    });
    token = res.data.data.token;
    apiClient.defaults.headers.Authorization = `Bearer ${token}`;
  });

  // 2. 获取用户信息
  await check('2️⃣  获取用户信息', async () => {
    await apiClient.get('/user/profile');
  });

  // 3. 任务列表
  await check('3️⃣  获取任务列表', async () => {
    await apiClient.get('/task/list?page=1&pageSize=10');
  });

  // 4. 钱包信息
  await check('4️⃣  获取钱包信息', async () => {
    await apiClient.get('/wallet/info');
  });

  // 5. 消息列表
  await check('5️⃣  获取消息列表', async () => {
    await apiClient.get('/message/list?type=SYSTEM&page=1');
  });

  // 6. 热门搜索
  await check('6️⃣  获取热门搜索', async () => {
    await apiClient.get('/search/hot');
  });

  const duration = ((Date.now() - startTime) / 1000).toFixed(2);
  const passRate = ((stats.passed / stats.total) * 100).toFixed(0);

  console.log('\n' + '='.repeat(50));
  console.log(`\n📊 检查完成 (耗时 ${duration}s)`);
  console.log(`   总计: ${stats.total} | 通过: ${stats.passed} | 失败: ${stats.failed}`);
  console.log(`   健康度: ${passRate}%\n`);

  if (stats.failed === 0) {
    log.success('所有接口正常！');
    process.exit(0);
  } else {
    log.warn(`${stats.failed}个接口异常，请检查日志`);
    process.exit(1);
  }
}

main();
