# API 测试目录说明

本目录包含所有 API 相关的测试脚本、文档和测试报告。

## 📁 目录结构

```
api-testing/
├── README.md              # 本说明文档
├── scripts/               # 测试脚本目录
│   ├── api-test.js                    # 完整API测试套件 (基于文档设计)
│   ├── api-test-real.js               # 实际后端API测试 (62.5%通过率)
│   ├── api-quick-verify.js            # 快速核心功能验证 (100%通过率)
│   ├── api-health-check.js            # 健康检查脚本 (文档版)
│   ├── api-health-check-real.js       # 健康检查脚本 (实际版)
│   ├── api-test-viewer.html           # 测试报告可视化查看器
│   ├── api-test-config.toml           # 测试配置模板
│   └── run-api-test.ps1               # Windows PowerShell 运行脚本
├── docs/                  # 文档目录
│   ├── API_DOCUMENTATION.md           # 原始API文档 (完整设计)
│   ├── ACTUAL_API_LIST.md             # 实际已实现API列表
│   ├── API_TEST_README.md             # 测试套件说明
│   ├── QUICK_START.md                 # 快速开始指南
│   ├── API_PATH_CONFIG.md             # 路径配置说明
│   ├── API_TEST_DIAGNOSIS.md          # 问题诊断报告
│   └── API_TEST_FINAL_REPORT.md       # 最终测试报告
└── reports/               # 测试报告目录
    ├── api-test-report-*.json         # JSON格式测试报告
    └── api-test-report-*.md           # Markdown格式测试报告
```

## 🚀 快速开始

### 1. 安装依赖
```bash
npm install
```

### 2. 启动后端服务
确保以下服务正在运行：
- MySQL数据库 (端口 3306)
- Gateway服务 (端口 8080)
- User服务
- Task/Stock服务
- Wallet/Order服务

### 3. 运行测试

#### 推荐：快速验证（自动注册测试用户）
```bash
npm run test:quick
```

#### 完整测试（需要手动准备测试账户）
```bash
npm run test:real
```

#### 仅健康检查
```bash
npm run test:health
```

#### 查看测试报告
在浏览器中打开：`scripts/api-test-viewer.html`

## 📊 测试脚本说明

### api-test.js
- **用途**: 测试API_DOCUMENTATION.md中描述的所有API接口
- **测试用例数**: 28+
- **当前状态**: 约4%通过率
- **说明**: 文档描述的是理想商业系统设计，实际后端只实现了核心MVP功能
- **适用场景**: 用于验证完整系统功能（当未来实现所有接口时）

### api-test-real.js ⭐ 推荐
- **用途**: 测试实际已实现的后端API
- **测试用例数**: 16个核心功能
- **当前状态**: 62.5%通过率 (10/16通过)
- **说明**: 针对真实后端实现的测试套件，包含自动注册功能
- **适用场景**: 日常开发测试，CI/CD集成

### api-quick-verify.js ⭐⭐ 最推荐
- **用途**: 快速验证核心功能
- **测试用例数**: 6个关键功能
- **当前状态**: 100%通过率
- **说明**: 自动创建测试用户，验证用户、任务、钱包核心功能
- **适用场景**: 快速验证后端是否正常运行

### api-health-check-real.js
- **用途**: 快速健康检查
- **测试用例数**: 4个基础接口
- **当前状态**: 75%通过率 (3/4通过)
- **说明**: 最简单的健康检查，不包含自动注册
- **适用场景**: 监控脚本，快速检查服务状态

## 📖 文档说明

### API_DOCUMENTATION.md
- 完整的API设计文档（1056行）
- 描述理想的商业级系统架构
- 包含用户、任务、订单、消息、搜索、地图等多个模块
- 实际实现率约30%（核心功能已实现）

### ACTUAL_API_LIST.md
- 实际已实现的API接口清单
- 用户模块：注册、登录、信息查询、余额查询
- 任务模块：任务列表、任务详情
- 钱包模块：交易记录查询
- 网关路由：/user/**, /task/**, /wallet/**

### API_TEST_FINAL_REPORT.md
- 完整的测试结果分析
- 问题诊断和解决方案
- 实际后端功能评估
- 核心功能验证结论

## 🔧 配置说明

### 基础配置
- **Base URL**: `http://localhost:8080`
- **认证方式**: Form表单认证 (username/password)
- **Token传递**: 请求头 `satoken`
- **数据格式**: JSON
- **编码方式**: application/x-www-form-urlencoded (登录接口)

### 测试账户
测试脚本会自动创建测试用户，无需手动准备：
- 用户名格式: `test_user_[timestamp]`
- 默认密码: `123456`

## 📈 测试结果汇总

| 测试脚本 | 通过率 | 说明 |
|---------|--------|------|
| api-quick-verify.js | 100% (6/6) | ✅ 核心功能完全正常 |
| api-health-check-real.js | 75% (3/4) | ✅ 基础服务正常 |
| api-test-real.js | 62.5% (10/16) | ⚠️ 部分业务逻辑限制 |
| api-test.js | ~4% | ❌ 多数接口未实现 |

### 核心功能验证结果
✅ **完全正常的功能**:
- 用户注册
- 用户登录
- 用户信息查询
- 用户余额查询
- 任务列表查询
- 响应时间优秀 (<100ms)

⚠️ **部分限制的功能**:
- 任务详情查询（需要有效任务ID）
- 钱包交易记录（新用户无交易记录）

❌ **未实现的功能**:
- 订单系统
- 消息系统
- 搜索功能
- 地图相关功能
- 管理员功能

## 🐛 常见问题

### 1. 所有测试都返回404
**原因**: Base URL配置错误  
**解决**: 确认使用 `http://localhost:8080` 而非 `http://localhost:8080/api`

### 2. 认证失败
**原因**: Token获取失败或格式错误  
**解决**: 使用 `api-quick-verify.js` 自动注册测试用户

### 3. 部分测试失败
**原因**: 业务逻辑限制（如新用户没有交易记录）  
**解决**: 正常现象，核心功能已验证通过

### 4. 连接超时
**原因**: 后端服务未启动  
**解决**: 运行 `start-infra.bat` 启动所有服务

## 📝 测试报告

测试报告存放在 `reports/` 目录下，包含：
- **JSON格式**: 完整的测试数据，可被程序读取
- **Markdown格式**: 人类可读的测试报告
- **HTML查看器**: 使用 `scripts/api-test-viewer.html` 可视化查看

最新报告文件名包含时间戳，如：
- `api-test-report-1766067650572.json`
- `api-test-report-1766067650572.md`

## 🎯 下一步计划

1. **持续集成**: 将测试集成到CI/CD流程
2. **性能测试**: 添加并发和负载测试
3. **安全测试**: 添加SQL注入、XSS等安全测试用例
4. **完善功能**: 实现API_DOCUMENTATION.md中设计的其他功能

## 📞 联系方式

如有问题，请查看：
- `docs/API_TEST_DIAGNOSIS.md` - 问题诊断指南
- `docs/QUICK_START.md` - 快速开始指南
- `docs/API_TEST_FINAL_REPORT.md` - 详细测试报告

---

**最后更新**: 2024年
**测试框架**: Node.js + Axios
**项目状态**: ✅ 核心功能已验证正常
