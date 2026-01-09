/**
 * Mock 数据服务
 * 开发阶段使用，正式环境请关闭
 */

// 模拟延迟
const delay = (ms = 300) => new Promise(resolve => setTimeout(resolve, ms))

// 模拟用户数据
const mockUsers = {
  user1: {
    userId: 'user1',
    nickname: '张三',
    phone: '13800138001',
    avatar: '/src/assets/default-avatar.svg',
    creditScore: 95,
    balance: 128.50,
    completedTasks: 23,
    publishedTasks: 8,
    campus: '北京大学'
  }
}

// 模拟任务数据 - 添加不同校区便于测试筛选
const mockTasks = [
  {
    taskId: 'task1',
    title: '帮取快递 紫荆公寓菜鸟驿站',
    description: '在紫荆公寓菜鸟驿站有一个快递，取货码 6-8-1234，帮忙送到宿舍楼下即可。',
    category: 'EXPRESS',
    bounty: 5,
    status: 'PUBLISHED',
    deadline: new Date(Date.now() + 3600000).toISOString(),
    location: { address: '紫荆公寓菜鸟驿站', lat: 39.9, lng: 116.3 },
    publisher: mockUsers.user1,
    createTime: new Date(Date.now() - 1800000).toISOString()
  },
  {
    taskId: 'task2',
    title: '代买奶茶 学研大厦一点点',
    description: '要一杯波霸奶茶，三分糖少冰，加珍珠。地址：学研大厦一点点。',
    category: 'TAKEOUT',
    bounty: 8,
    status: 'PUBLISHED',
    deadline: new Date(Date.now() + 7200000).toISOString(),
    location: { address: '学研大厦一点点', lat: 39.91, lng: 116.31 },
    publisher: mockUsers.user1,
    createTime: new Date(Date.now() - 3600000).toISOString()
  },
  {
    taskId: 'task3',
    title: '打印论文 西区宿舍',
    description: '需要打印50页论文，双面打印，带装订。送到西区宿舍3号楼。',
    category: 'PRINT',
    bounty: 15,
    status: 'PUBLISHED',
    deadline: new Date(Date.now() + 86400000).toISOString(),
    location: { address: '西区宿舍打印店', lat: 39.905, lng: 116.305 },
    publisher: mockUsers.user1,
    createTime: new Date(Date.now() - 7200000).toISOString()
  },
  {
    taskId: 'task4',
    title: '代购超市物品 东区宿舍',
    description: '帮忙在东区超市买几样东西：牛奶1箱、方便面2袋、纸巾1提，送到东区宿舍5号楼。',
    category: 'PURCHASE',
    bounty: 10,
    status: 'CLAIMED',
    deadline: new Date(Date.now() + 10800000).toISOString(),
    location: { address: '东区宿舍超市', lat: 39.902, lng: 116.308 },
    publisher: mockUsers.user1,
    createTime: new Date(Date.now() - 5400000).toISOString()
  },
  {
    taskId: 'task5',
    title: '数学作业辅导 紫荆公寓',
    description: '高数期末复习，需要讲解几道重点题型，大概1-2小时。在紫荆公寓自习室。',
    category: 'STUDY',
    bounty: 50,
    status: 'PUBLISHED',
    deadline: new Date(Date.now() + 172800000).toISOString(),
    location: { address: '紫荆公寓自习室', lat: 39.903, lng: 116.304 },
    publisher: mockUsers.user1,
    createTime: new Date(Date.now() - 10800000).toISOString()
  },
  {
    taskId: 'task6',
    title: '学研大厦取文件',
    description: '帮忙到学研大厦A座取一份重要文件。',
    category: 'EXPRESS',
    bounty: 12,
    status: 'PUBLISHED',
    deadline: new Date(Date.now() + 3600000).toISOString(),
    location: { address: '学研大厦A座', lat: 39.904, lng: 116.306 },
    publisher: mockUsers.user1,
    createTime: new Date(Date.now() - 900000).toISOString()
  }
]

// 模拟订单数据
const mockOrders = [
  {
    orderId: 'order1',
    taskId: 'task1',
    title: '帮取快递 菜鸟驿站',
    description: '在北门菜鸟驿站有一个快递...',
    bounty: 5,
    status: 'IN_PROGRESS',
    publisher: mockUsers.user1,
    receiver: { ...mockUsers.user1, userId: 'user2', nickname: '李四' },
    createTime: new Date(Date.now() - 1800000).toISOString(),
    timeline: [
      { type: 'CREATED', title: '任务发布', time: new Date(Date.now() - 3600000).toISOString() },
      { type: 'CLAIMED', title: '任务被接单', time: new Date(Date.now() - 1800000).toISOString() }
    ]
  }
]

// 模拟消息数据
const mockMessages = [
  {
    messageId: 'msg1',
    type: 'ORDER',
    title: '订单状态更新',
    content: '您的任务「帮取快递 菜鸟驿站」已被接单，请保持联系方式畅通。',
    isRead: false,
    createTime: new Date(Date.now() - 300000).toISOString(),
    data: { orderId: 'order1' }
  },
  {
    messageId: 'msg2',
    type: 'SYSTEM',
    title: '欢迎使用 Uni-Bounty',
    content: '欢迎加入校园悬赏任务平台，快去发布或接取任务吧！',
    isRead: true,
    createTime: new Date(Date.now() - 86400000).toISOString()
  }
]

// Mock API 服务
export const mockService = {
  // 用户相关
  async login(phone, code) {
    await delay(500)
    if (phone === '13800138001' && code === '123456') {
      return {
        code: 200,
        data: {
          token: 'mock_token_' + Date.now(),
          userInfo: mockUsers.user1
        },
        message: '登录成功'
      }
    }
    return { code: 400, message: '验证码错误' }
  },

  async getProfile() {
    await delay(200)
    return { code: 200, data: mockUsers.user1 }
  },

  // 任务相关
  async getTaskList(params) {
    await delay(300)
    const { page = 1, pageSize = 10, sortBy = 'createTime', category, campus } = params
    
    let list = [...mockTasks]
    
    // 按类别筛选
    if (category) {
      list = list.filter(t => t.category === category)
    }
    
    // 按校区筛选 - 检查地址中是否包含校区名称
    if (campus) {
      list = list.filter(t => {
        const address = t.location?.address || ''
        const publisherCampus = t.publisher?.campus || ''
        return address.includes(campus) || publisherCampus.includes(campus)
      })
    }
    
    // 排序
    if (sortBy === 'bounty') {
      list.sort((a, b) => b.bounty - a.bounty)
    } else if (sortBy === 'createTime') {
      list.sort((a, b) => new Date(b.createTime) - new Date(a.createTime))
    }
    
    const start = (page - 1) * pageSize
    const pagedList = list.slice(start, start + pageSize)
    
    return {
      code: 200,
      data: {
        list: pagedList,
        total: list.length,
        page,
        pageSize
      }
    }
  },

  async getTaskDetail(taskId) {
    await delay(200)
    const task = mockTasks.find(t => t.taskId === taskId)
    if (task) {
      return { code: 200, data: task }
    }
    return { code: 404, message: '任务不存在' }
  },

  async grabTask(taskId) {
    await delay(800)
    // 模拟60%成功率
    if (Math.random() > 0.4) {
      return {
        code: 200,
        message: '抢单成功',
        data: { orderId: 'order_' + Date.now() }
      }
    }
    return { code: 400, message: '手慢了，任务已被其他人抢走' }
  },

  async publishTask(data) {
    await delay(500)
    const newTask = {
      taskId: 'task_' + Date.now(),
      ...data,
      status: 'PUBLISHED',
      publisher: mockUsers.user1,
      createTime: new Date().toISOString()
    }
    mockTasks.unshift(newTask)
    return { code: 200, data: { taskId: newTask.taskId }, message: '发布成功' }
  },

  async searchTask(keyword) {
    await delay(300)
    const list = mockTasks.filter(t => 
      t.title.includes(keyword) || t.description.includes(keyword)
    )
    return {
      code: 200,
      data: { list, total: list.length }
    }
  },

  async getHotSearch() {
    await delay(100)
    return { code: 200, data: ['快递代取', '外卖代拿', '打印文件', '代购代买'] }
  },

  // 订单相关
  async getOrderList(params) {
    await delay(300)
    return {
      code: 200,
      data: {
        list: mockOrders,
        total: mockOrders.length
      }
    }
  },

  async getOrderDetail(orderId) {
    await delay(200)
    const order = mockOrders.find(o => o.orderId === orderId)
    if (order) {
      return { code: 200, data: order }
    }
    return { code: 404, message: '订单不存在' }
  },

  // 消息相关
  async getMessageList(params) {
    await delay(200)
    let list = [...mockMessages]
    if (params.type && params.type !== 'ALL') {
      list = list.filter(m => m.type === params.type)
    }
    return {
      code: 200,
      data: {
        list,
        total: list.length,
        unreadCount: list.filter(m => !m.isRead).length
      }
    }
  },

  async markMessageRead(ids) {
    await delay(100)
    ids.forEach(id => {
      const msg = mockMessages.find(m => m.messageId === id)
      if (msg) msg.isRead = true
    })
    return { code: 200, message: '操作成功' }
  },

  // 钱包相关
  async getBalance() {
    await delay(200)
    return { code: 200, data: { balance: 128.50, frozenBalance: 10 } }
  },

  async getTransactions(params) {
    await delay(300)
    return {
      code: 200,
      data: {
        list: [
          { id: '1', type: 'income', amount: 15, description: '任务完成收入', createTime: new Date(Date.now() - 86400000).toISOString() },
          { id: '2', type: 'expense', amount: -5, description: '发布任务冻结', createTime: new Date(Date.now() - 172800000).toISOString() }
        ],
        total: 2
      }
    }
  }
}

// 是否启用 Mock
export const useMock = import.meta.env.VITE_USE_MOCK === 'true'
