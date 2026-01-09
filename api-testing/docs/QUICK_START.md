# 🚀 快速开始指南

## 📦 第一步：安装依赖

在项目目录打开终端，运行：

```bash
npm install
```

这将安装 `axios` 依赖包。

---

## ⚡ 第二步：快速健康检查

### 方法 1：使用 npm 命令（推荐）
```bash
npm run health
```

### 方法 2：使用 PowerShell 脚本（Windows）
```powershell
.\run-api-test.ps1 -Type health
```

### 方法 3：直接运行
```bash
node api-health-check.js
```

**预期输出：**
```
🏥 Uni-Bounty API 健康检查
==================================================

✅ 1️⃣  用户登录
✅ 2️⃣  获取用户信息
✅ 3️⃣  获取任务列表
✅ 4️⃣  获取钱包信息
✅ 5️⃣  获取消息列表
✅ 6️⃣  获取热门搜索

==================================================

📊 检查完成 (耗时 2.35s)
   总计: 6 | 通过: 6 | 失败: 0
   健康度: 100%

✅ 所有接口正常！
```

---

## 🧪 第三步：完整 API 测试

### 运行完整测试
```bash
npm test
```

或指定环境：
```bash
npm run test:dev    # 开发环境（默认）
npm run test:test   # 测试环境
npm run test:prod   # 生产环境
```

### 使用 PowerShell 脚本
```powershell
# 完整测试 - 开发环境
.\run-api-test.ps1 -Type full

# 完整测试 - 测试环境
.\run-api-test.ps1 -Type full -Env test
```

**完整测试包含 28+ 个测试用例，需要 15-30 秒**

---

## 📊 第四步：查看测试报告

测试完成后会生成两个报告文件：

1. **JSON 报告**：`api-test-report-[时间戳].json`
2. **Markdown 报告**：`api-test-report-[时间戳].md`

### 在浏览器中查看
1. 双击打开 `api-test-viewer.html`
2. 拖拽或点击上传 JSON 报告文件
3. 查看可视化测试结果

![测试报告查看器示例](https://via.placeholder.com/800x400/667eea/ffffff?text=Test+Report+Viewer)

---

## 🔧 常见问题

### ❓ 1. 提示"未检测到 Node.js"
**解决方案：** 安装 Node.js
- 下载地址：https://nodejs.org/
- 推荐版本：18.x 或更高

验证安装：
```bash
node --version
npm --version
```

### ❓ 2. 测试失败："ECONNREFUSED" 或 "connect timeout"
**原因：** 后端服务未启动

**解决方案：**
1. 确认后端服务已启动
2. 检查端口号是否正确（默认 8080）
3. 修改 `api-test.js` 中的 `BASE_URL`

### ❓ 3. 所有测试都返回 401 Unauthorized
**原因：** 登录失败或 Token 无效

**解决方案：**
1. 检查测试账号是否正确
2. 确认验证码是否有效（默认 123456）
3. 查看后端日志排查问题

### ❓ 4. 限流测试失败
**原因：** Sentinel 未配置或未启用

**解决方案：**
- 这是正常的，如果不需要测试限流，可以在配置中跳过
- 修改 `api-test-config.toml`：
  ```toml
  [options]
  skipRateLimitTest = true
  ```

### ❓ 5. PowerShell 脚本无法运行
**错误信息：** "因为在此系统上禁止运行脚本"

**解决方案：**
```powershell
# 以管理员身份运行 PowerShell
Set-ExecutionPolicy RemoteSigned -Scope CurrentUser
```

---

## 📝 自定义测试

### 修改测试环境
编辑 `api-test.js`：
```javascript
const CONFIG = {
  dev: {
    baseURL: 'http://你的后端地址/api',  // 修改这里
    timeout: 10000
  }
};
```

### 修改测试账号
编辑 `api-test.js`：
```javascript
const TEST_ACCOUNTS = {
  normal: { 
    phone: '你的测试手机号',  // 修改这里
    code: '你的验证码'        // 修改这里
  }
};
```

### 添加新的测试用例
参考 `API_TEST_README.md` 中的"自定义测试"章节

---

## 🎯 测试目标

| 通过率 | 评级 | 说明 |
|--------|------|------|
| ≥ 95% | 🌟🌟🌟 优秀 | API 状态健康，可以部署 |
| 80-94% | 🌟🌟 良好 | 大部分接口正常，建议修复失败项 |
| 60-79% | 🌟 一般 | 存在较多问题，需要优先修复 |
| < 60% | ⚠️ 差 | 严重问题，禁止部署 |

---

## 📞 获取帮助

- **完整文档**：查看 `API_TEST_README.md`
- **API 文档**：查看 `API_DOCUMENTATION.md`
- **问题反馈**：GitHub Issues

---

**祝测试顺利！🎉**
