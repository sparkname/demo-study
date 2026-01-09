/**
 * Uni-Bounty API 实际接口健康检查
 * 根据实际后端代码适配
 */

const axios = require('axios');

const BASE_URL = 'http://localhost:8080';
const TIMEOUT = 5000;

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
    const msg = error.response?.data?.msg || error.response?.data?.message || error.message;
    log.error(`${name} - ${msg}`);
    return false;
  }
}

async function main() {
  console.log('\n🏥 Uni-Bounty API 健康检查（实际接口版本）\n' + '='.repeat(50) + '\n');
  const startTime = Date.now();

  // 1. 用户登录 - 使用实际的接口格式
  await check('1️⃣  用户登录', async () => {
    // 根据UserController，登录使用 username + password（表单格式）
    const params = new URLSearchParams();
    params.append('username', 'admin');
    params.append('password', '123456');
    
    const res = await axios.post(`${BASE_URL}/user/login`, params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    });
    
    if (res.data.code === 200) {
      token = res.data.data.tokenInfo.tokenValue;
      apiClient.defaults.headers['satoken'] = token;
    }
  });

  // 2. 获取用户信息 - 实际接口是 /user/info
  await check('2️⃣  获取用户信息', async () => {
    await apiClient.get('/user/info');
  });

  // 3. 任务列表
  await check('3️⃣  获取任务列表', async () => {
    await apiClient.get('/task/list?current=1&size=10');
  });

  // 4. 钱包信息
  await check('4️⃣  获取钱包信息', async () => {
    await apiClient.get('/wallet/balance');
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
  } else if (stats.failed <= 1) {
    log.info('大部分接口正常');
    process.exit(0);
  } else {
    log.warn(`${stats.failed}个接口异常，请检查日志`);
    process.exit(1);
  }
}

main();
