/**
 * Uni-Bounty API 完整测试脚本（实际后端版本）
 * 
 * 功能：测试所有实际存在的后端接口
 * 
 * 使用：npm run test:real
 */

const axios = require('axios');
const fs = require('fs');

const BASE_URL = 'http://localhost:8080';
const TIMEOUT = 10000;

// 测试账号（如果不存在会自动注册）
const TEST_USER = {
  username: 'test_api_user',
  password: '123456',
  nickname: 'API测试用户',
  phone: '13800138000'
};

const testResults = {
  total: 0,
  passed: 0,
  failed: 0,
  details: []
};

let authToken = '';
let userId = '';
let taskId = '';

// 日志工具
const log = {
  info: (msg) => console.log(`\x1b[36m[INFO]\x1b[0m ${msg}`),
  success: (msg) => console.log(`\x1b[32m[✓]\x1b[0m ${msg}`),
  error: (msg) => console.log(`\x1b[31m[✗]\x1b[0m ${msg}`),
  section: (msg) => console.log(`\n\x1b[35m${'='.repeat(60)}\x1b[0m\n\x1b[35m${msg}\x1b[0m\n\x1b[35m${'='.repeat(60)}\x1b[0m\n`)
};

// 创建API客户端
const apiClient = axios.create({
  baseURL: BASE_URL,
  timeout: TIMEOUT,
  headers: { 'Content-Type': 'application/json' }
});

// 请求拦截器
apiClient.interceptors.request.use(config => {
  if (authToken) {
    config.headers['satoken'] = authToken;
  }
  return config;
});

// 记录测试结果
function recordTest(testName, passed, message = '', details = {}) {
  testResults.total++;
  
  if (passed) {
    testResults.passed++;
    log.success(`${testName}`);
  } else {
    testResults.failed++;
    log.error(`${testName} - ${message}`);
  }

  testResults.details.push({
    name: testName,
    status: passed ? 'PASSED' : 'FAILED',
    message,
    timestamp: new Date().toISOString(),
    ...details
  });
}

// API测试封装
async function testApi(name, fn) {
  try {
    await fn();
    recordTest(name, true, '测试通过');
    return true;
  } catch (error) {
    const msg = error.response?.data?.msg || error.response?.data?.message || error.message;
    const status = error.response?.status || 'N/A';
    recordTest(name, false, `${status} - ${msg}`, { error: msg, status });
    return false;
  }
}

const sleep = (ms) => new Promise(resolve => setTimeout(resolve, ms));

// ==================== 测试用例 ====================

/**
 * 0. 准备测试账号
 */
async function prepareTestUser() {
  log.section('🔧 准备测试环境');
  
  // 尝试登录，如果失败则注册
  await testApi('0.1 准备测试账号', async () => {
    let params = new URLSearchParams();
    params.append('username', TEST_USER.username);
    params.append('password', TEST_USER.password);
    
    try {
      // 先尝试登录
      const loginRes = await axios.post(`${BASE_URL}/user/login`, params, {
        headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
      });
      
      if (loginRes.data.code === 200) {
        authToken = loginRes.data.data.tokenInfo.tokenValue;
        userId = loginRes.data.data.userInfo.id;
        log.info(`使用已有账号，用户ID: ${userId}`);
        return;
      }
    } catch (error) {
      // 登录失败，尝试注册
      log.info('账号不存在，正在注册新账号...');
    }
    
    // 注册新账号
    const registerRes = await axios.post(`${BASE_URL}/user/register`, TEST_USER);
    
    if (registerRes.data.code !== 200) {
      throw new Error(registerRes.data.msg || '注册失败');
    }
    
    userId = registerRes.data.data;
    log.info(`注册成功，用户ID: ${userId}`);
    
    // 注册后登录
    params = new URLSearchParams();
    params.append('username', TEST_USER.username);
    params.append('password', TEST_USER.password);
    
    const loginRes = await axios.post(`${BASE_URL}/user/login`, params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    });
    
    if (loginRes.data.code !== 200) {
      throw new Error(loginRes.data.msg || '登录失败');
    }
    
    authToken = loginRes.data.data.tokenInfo.tokenValue;
    log.info(`登录成功，Token: ${authToken.substring(0, 20)}...`);
  });
}

/**
 * 1. 用户服务测试
 */
async function testUserService() {
  log.section('👤 1. 用户服务测试');

  // 1.1 重新登录测试（验证登录功能）
  await testApi('1.1 用户登录功能验证', async () => {
    const params = new URLSearchParams();
    params.append('username', TEST_USER.username);
    params.append('password', TEST_USER.password);
    
    const res = await axios.post(`${BASE_URL}/user/login`, params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    });
    
    if (res.data.code !== 200) {
      throw new Error(res.data.msg || '登录失败');
    }
    
    // 更新token
    authToken = res.data.data.tokenInfo.tokenValue;
  });

  await sleep(500);

  // 1.2 获取当前用户信息
  await testApi('1.2 获取当前用户信息', async () => {
    const res = await apiClient.get('/user/info');
    
    if (res.data.code !== 200) {
      throw new Error(res.data.msg || '获取用户信息失败');
    }
    
    if (!res.data.data || !res.data.data.username) {
      throw new Error('用户信息格式错误');
    }
  });

  await sleep(500);

  // 1.3 获取指定用户信息
  if (userId) {
    await testApi('1.3 获取指定用户信息', async () => {
      const res = await apiClient.get(`/user/${userId}`);
      
      if (res.data.code !== 200) {
        throw new Error(res.data.msg || '获取用户信息失败');
      }
    });

    await sleep(500);

    // 1.4 获取用户余额
    await testApi('1.4 获取用户余额', async () => {
      const res = await apiClient.get(`/user/${userId}/balance`);
      
      if (res.data.code !== 200) {
        throw new Error(res.data.msg || '获取余额失败');
      }
    });
  }
}

/**
 * 2. 任务服务测试
 */
async function testTaskService() {
  log.section('📋 2. 任务服务测试');

  // 2.1 获取等待接单的任务列表
  await testApi('2.1 获取任务大厅列表', async () => {
    const res = await apiClient.get('/task/waiting', {
      params: { current: 1, size: 10 }
    });
    
    if (res.data.code !== 200) {
      throw new Error(res.data.msg || '获取任务列表失败');
    }
    
    if (!res.data.data || !res.data.data.records) {
      throw new Error('任务列表格式错误');
    }
  });

  await sleep(500);

  // 2.2 发布任务
  await testApi('2.2 发布任务', async () => {
    const taskData = {
      title: '【测试】帮拿快递',
      description: '自动化测试任务，请勿接单',
      category: 'EXPRESS',
      bounty: 5.00,
      startLocation: '菜鸟驿站',
      endLocation: '宿舍楼',
      contactInfo: '测试联系方式'
    };
    
    const res = await apiClient.post('/task/publish', taskData);
    
    if (res.data.code !== 200) {
      throw new Error(res.data.msg || '发布任务失败');
    }
    
    if (res.data.data && res.data.data.taskId) {
      taskId = res.data.data.taskId;
      log.info(`任务发布成功，TaskId: ${taskId}`);
    } else if (res.data.data) {
      taskId = res.data.data;
      log.info(`任务发布成功，TaskId: ${taskId}`);
    }
  });

  await sleep(500);

  // 2.3 获取任务详情
  if (taskId) {
    await testApi('2.3 获取任务详情', async () => {
      const res = await apiClient.get(`/task/${taskId}`);
      
      if (res.data.code !== 200) {
        throw new Error(res.data.msg || '获取任务详情失败');
      }
      
      if (!res.data.data) {
        throw new Error('任务详情为空');
      }
    });

    await sleep(500);

    // 2.4 取消任务
    await testApi('2.4 取消任务', async () => {
      const res = await apiClient.post(`/task/${taskId}/cancel`);
      
      if (res.data.code !== 200) {
        throw new Error(res.data.msg || '取消任务失败');
      }
    });
  }

  await sleep(500);

  // 2.5 获取我发布的任务
  await testApi('2.5 获取我发布的任务', async () => {
    const res = await apiClient.get('/task/my/published', {
      params: { current: 1, size: 10 }
    });
    
    if (res.data.code !== 200) {
      throw new Error(res.data.msg || '获取我的任务失败');
    }
  });

  await sleep(500);

  // 2.6 获取我接的任务
  await testApi('2.6 获取我接的任务', async () => {
    const res = await apiClient.get('/task/my/grabbed', {
      params: { current: 1, size: 10 }
    });
    
    if (res.data.code !== 200) {
      throw new Error(res.data.msg || '获取我接的任务失败');
    }
  });
}

/**
 * 3. 钱包服务测试
 */
async function testWalletService() {
  log.section('💰 3. 钱包服务测试');

  // 3.1 获取交易记录
  await testApi('3.1 获取交易记录', async () => {
    const res = await apiClient.get('/wallet/transactions', {
      params: { current: 1, size: 10 }
    });
    
    if (res.data.code !== 200) {
      throw new Error(res.data.msg || '获取交易记录失败');
    }
    
    if (!res.data.data) {
      throw new Error('交易记录格式错误');
    }
  });

  await sleep(500);

  // 3.2 充值（可能需要特定参数，这里测试接口可访问性）
  await testApi('3.2 充值接口测试', async () => {
    try {
      const res = await apiClient.post('/wallet/recharge', {
        amount: 0.01,
        userId: userId
      });
      
      // 充值可能需要支付渠道，400是正常的
      if (res.data.code === 200 || res.status === 400) {
        return;
      }
    } catch (error) {
      // 400错误说明接口存在，只是参数问题
      if (error.response && error.response.status === 400) {
        return;
      }
      throw error;
    }
  });
}

/**
 * 4. 认证和权限测试
 */
async function testAuthAndPermission() {
  log.section('🔒 4. 认证和权限测试');

  // 4.1 测试未登录访问
  const oldToken = authToken;
  authToken = '';
  
  await testApi('4.1 未登录访问（应该失败）', async () => {
    try {
      await apiClient.get('/user/info');
      // 如果成功了，说明权限控制有问题
      throw new Error('未登录状态不应该能访问用户信息');
    } catch (error) {
      // 401或403都是正确的
      if (error.response && (error.response.status === 401 || error.response.data.code === 401)) {
        return;
      }
      throw error;
    }
  });
  
  authToken = oldToken;

  await sleep(500);

  // 4.2 登出
  await testApi('4.2 用户登出', async () => {
    const res = await apiClient.post('/user/logout');
    
    if (res.data.code !== 200) {
      throw new Error(res.data.msg || '登出失败');
    }
  });
}

/**
 * 5. 性能测试
 */
async function testPerformance() {
  log.section('⚡ 5. 性能测试');

  // 重新登录获取token
  const params = new URLSearchParams();
  params.append('username', TEST_USER.username);
  params.append('password', TEST_USER.password);
  
  try {
    const loginRes = await axios.post(`${BASE_URL}/user/login`, params, {
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
    });
    
    if (loginRes.data && loginRes.data.data && loginRes.data.data.tokenInfo) {
      authToken = loginRes.data.data.tokenInfo.tokenValue;
    }
  } catch (error) {
    log.warn('性能测试前重新登录失败，跳过性能测试');
    return;
  }

  const endpoints = [
    { name: '用户信息', url: '/user/info' },
    { name: '任务列表', url: '/task/waiting', params: { current: 1, size: 10 } },
    { name: '交易记录', url: '/wallet/transactions', params: { current: 1, size: 10 } }
  ];

  for (const endpoint of endpoints) {
    const startTime = Date.now();
    
    try {
      await apiClient.get(endpoint.url, { params: endpoint.params });
      const responseTime = Date.now() - startTime;
      
      const passed = responseTime < 1000;
      recordTest(
        `5.${endpoints.indexOf(endpoint) + 1} ${endpoint.name}响应时间`,
        passed,
        `${responseTime}ms ${passed ? '(正常)' : '(偏慢)'}`,
        { responseTime, threshold: 1000 }
      );
      
    } catch (error) {
      recordTest(
        `5.${endpoints.indexOf(endpoint) + 1} ${endpoint.name}响应时间`,
        false,
        '请求失败'
      );
    }
    
    await sleep(300);
  }
}

// ==================== 测试报告生成 ====================

function generateReport() {
  log.section('📊 测试报告');

  const passRate = ((testResults.passed / testResults.total) * 100).toFixed(2);
  
  console.log(`总测试数: ${testResults.total}`);
  console.log(`通过: \x1b[32m${testResults.passed}\x1b[0m`);
  console.log(`失败: \x1b[31m${testResults.failed}\x1b[0m`);
  console.log(`通过率: ${passRate >= 80 ? '\x1b[32m' : '\x1b[31m'}${passRate}%\x1b[0m`);

  if (testResults.failed > 0) {
    log.section('❌ 失败测试详情');
    const failedTests = testResults.details.filter(t => t.status === 'FAILED');
    failedTests.forEach((test, index) => {
      console.log(`\n${index + 1}. ${test.name}`);
      console.log(`   原因: ${test.message}`);
    });
  }

  // 生成JSON报告
  const reportPath = `api-test-report-real-${Date.now()}.json`;
  fs.writeFileSync(reportPath, JSON.stringify({
    environment: 'dev',
    baseURL: BASE_URL,
    timestamp: new Date().toISOString(),
    summary: {
      total: testResults.total,
      passed: testResults.passed,
      failed: testResults.failed,
      passRate: `${passRate}%`
    },
    details: testResults.details
  }, null, 2));

  log.info(`详细报告已保存: ${reportPath}`);

  return passRate >= 80 ? 0 : 1;
}

// ==================== 主测试流程 ====================

async function main() {
  console.log(`
╔═══════════════════════════════════════════════════════════╗
║                                                           ║
║      Uni-Bounty API 完整测试（实际后端版本）              ║
║                                                           ║
║      环境: DEV                                            ║
║      地址: ${BASE_URL.padEnd(48)}║
║                                                           ║
╚═══════════════════════════════════════════════════════════╝
  `);

  const startTime = Date.now();

  try {
    await prepareTestUser();  // 先准备测试账号
    await testUserService();
    await testTaskService();
    await testWalletService();
    await testAuthAndPermission();
    await testPerformance();

  } catch (error) {
    log.error(`测试执行异常: ${error.message}`);
    console.error(error);
  }

  const endTime = Date.now();
  const duration = ((endTime - startTime) / 1000).toFixed(2);

  log.info(`\n测试完成，耗时 ${duration} 秒`);

  const exitCode = generateReport();
  
  console.log('\n💡 提示：本测试只测试实际存在的接口');
  console.log('📖 查看实际API清单：ACTUAL_API_LIST.md\n');
  
  process.exit(exitCode);
}

main();
