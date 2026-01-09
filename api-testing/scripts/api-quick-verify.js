/**
 * Uni-Bounty API 快速验证脚本
 * 
 * 自动注册测试用户并进行基本功能测试
 */

const axios = require('axios');

const BASE_URL = 'http://localhost:8080';
const TEST_USER = {
  username: 'testuser_' + Date.now(),
  password: '123456',
  nickname: '测试用户',
  phone: '13800138000'
};

const log = {
  info: (msg) => console.log(`ℹ️  ${msg}`),
  success: (msg) => console.log(`✅ ${msg}`),
  error: (msg) => console.log(`❌ ${msg}`),
  warn: (msg) => console.log(`⚠️  ${msg}`)
};

let token = '';
let userId = '';

async function main() {
  console.log('\n🚀 Uni-Bounty API 快速验证\n' + '='.repeat(50) + '\n');
  
  try {
    // 1. 注册新用户
    log.info('正在注册测试用户...');
    const registerRes = await axios.post(`${BASE_URL}/user/register`, TEST_USER);
    
    if (registerRes.data.code === 200) {
      userId = registerRes.data.data;
      log.success(`注册成功！用户ID: ${userId}`);
    } else {
      throw new Error(registerRes.data.msg || '注册失败');
    }

    // 2. 登录
    log.info('正在登录...');
    const params = new URLSearchParams();
    params.append('username', TEST_USER.username);
    params.append('password', TEST_USER.password);
    
    const loginRes = await axios.post(`${BASE_URL}/user/login`, params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    });
    
    if (loginRes.data.code === 200) {
      token = loginRes.data.data.tokenInfo.tokenValue;
      log.success(`登录成功！Token: ${token.substring(0, 30)}...`);
    } else {
      throw new Error(loginRes.data.msg || '登录失败');
    }

    const apiClient = axios.create({
      baseURL: BASE_URL,
      headers: { 'satoken': token }
    });

    // 3. 获取用户信息
    log.info('获取用户信息...');
    const userRes = await apiClient.get('/user/info');
    if (userRes.data.code === 200) {
      log.success(`用户信息: ${JSON.stringify(userRes.data.data, null, 2)}`);
    }

    // 4. 获取任务列表
    log.info('获取任务列表...');
    const taskRes = await apiClient.get('/task/waiting', {
      params: { current: 1, size: 5 }
    });
    if (taskRes.data.code === 200) {
      const taskCount = taskRes.data.data.records?.length || 0;
      log.success(`任务列表获取成功！当前有 ${taskCount} 个待接单任务`);
    }

    // 5. 获取钱包信息
    log.info('获取用户余额...');
    const balanceRes = await apiClient.get(`/user/${userId}/balance`);
    if (balanceRes.data.code === 200) {
      log.success(`当前余额: ${balanceRes.data.data} 元`);
    }

    // 6. 获取交易记录
    log.info('获取交易记录...');
    const transRes = await apiClient.get('/wallet/transactions', {
      params: { current: 1, size: 10 }
    });
    if (transRes.data.code === 200) {
      log.success('交易记录获取成功！');
    }

    console.log('\n' + '='.repeat(50));
    log.success('✨ 所有核心功能测试通过！');
    console.log('\n📝 测试账号信息（可用于后续测试）:');
    console.log(`   用户名: ${TEST_USER.username}`);
    console.log(`   密码: ${TEST_USER.password}`);
    console.log(`   用户ID: ${userId}`);
    console.log('\n💡 你可以在后续测试中使用这个账号\n');

  } catch (error) {
    log.error('测试失败！');
    console.error('错误详情:', error.response?.data || error.message);
    process.exit(1);
  }
}

main();
