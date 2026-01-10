<template>
  <div class="messages-page">
    <van-nav-bar
      title="消息通知"
      left-arrow
      @click-left="goBack"
    >
      <template #right>
        <span class="read-all" @click="markAllRead">全部已读</span>
      </template>
    </van-nav-bar>
    
    <!-- 消息类型 Tab -->
    <van-tabs v-model:active="activeTab" color="#FF5722" class="sticky-tabs" @change="onTabChange">
      <van-tab title="全部" name="ALL" />
      <van-tab title="任务" name="TASK" />
      <van-tab title="订单" name="ORDER" />
      <van-tab title="系统" name="SYSTEM" />
    </van-tabs>
    
    <!-- 消息列表 -->
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多消息了"
        @load="loadMore"
      >
        <div 
          v-for="msg in messages"
          :key="msg.messageId || msg.id"
          :class="['message-item', { unread: !msg.isRead }]"
          @click="handleClick(msg)"
        >
          <div class="icon">
            {{ getIcon(msg.type) }}
          </div>
          <div class="content">
            <h4 class="title">{{ getMessageTitle(msg) }}</h4>
            <p class="text ellipsis-2">{{ parseMessageContent(msg) }}</p>
            <span class="time">{{ formatTime(msg.createTime) }}</span>
          </div>
          <van-icon v-if="!msg.isRead" name="circle" class="dot" color="#FF5722" size="8" />
        </div>
        
        <!-- 空状态 -->
        <div v-if="!loading && messages.length === 0" class="empty-state">
          <div class="empty-icon">📭</div>
          <p class="empty-text">暂无消息</p>
        </div>
      </van-list>
    </van-pull-refresh>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Toast } from 'vant'
import { messageApi } from '@/api/message'
import { useUserStore } from '@/stores/user'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const router = useRouter()
const userStore = useUserStore()

// 状态
const activeTab = ref('ALL')
const allMessages = ref([])  // 存储所有消息
const messages = ref([])     // 当前显示的消息列表
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
const page = ref(1)

// 图标映射
function getIcon(type) {
  const icons = {
    TASK: '📋',
    TASK_GRABBED: '🎯',
    TASK_SUBMITTED: '✅',
    TASK_COMPLETED: '🎉',
    ORDER: '📦',
    SYSTEM: '🔔',
    WALLET: '💰',
    PRIVATE: '💬'
  }
  return icons[type] || '📩'
}

// 解析消息内容（处理 JSON 格式）
function parseMessageContent(msg) {
  if (!msg.content) return ''
  
  // 尝试解析 JSON 格式的消息内容
  if (msg.content.startsWith('{')) {
    try {
      const parsed = JSON.parse(msg.content)
      // 如果是私聊消息，返回实际内容
      if (parsed.content) {
        return parsed.content
      }
      // 如果是其他格式的 JSON，尝试提取有意义的内容
      if (parsed.message) {
        return parsed.message
      }
      if (parsed.text) {
        return parsed.text
      }
    } catch (e) {
      // 解析失败，返回原始内容
    }
  }
  
  return msg.content
}

// 获取消息显示的标题
function getMessageTitle(msg) {
  if (msg.title) return msg.title
  
  const typeTitles = {
    TASK_GRABBED: '任务被接单',
    TASK_SUBMITTED: '任务已提交',
    TASK_COMPLETED: '任务已完成',
    PRIVATE: '私聊消息',
    SYSTEM: '系统通知',
    WALLET: '钱包通知'
  }
  
  return typeTitles[msg.type] || '消息通知'
}

// 格式化时间
function formatTime(time) {
  return dayjs(time).fromNow()
}

// 加载消息
async function loadMore() {
  if (loading.value || finished.value) return
  
  loading.value = true
  
  try {
    const params = {
      page: page.value,
      pageSize: 20
    }
    
    // 如果有类型过滤，添加到参数
    if (activeTab.value !== 'ALL') {
      params.type = activeTab.value
    }
    
    const res = await messageApi.getList(params)
    
    if (res.code === 200) {
      const newList = res.data?.list || []
      
      if (page.value === 1) {
        allMessages.value = newList
      } else {
        allMessages.value.push(...newList)
      }
      
      // 根据当前Tab过滤消息
      filterMessages()
      
      page.value++
      
      // 更新未读数
      if (res.data?.unreadCount !== undefined) {
        userStore.setUnreadCount(res.data.unreadCount)
      }
      
      const total = res.data?.total || 0
      if (newList.length === 0 || allMessages.value.length >= total) {
        finished.value = true
      }
    } else {
      // 加载失败，使用本地模拟数据
      if (page.value === 1) {
        allMessages.value = getLocalMessages()
        filterMessages()
      }
      finished.value = true
    }
  } catch (error) {
    // 加载失败，使用本地模拟数据
    if (page.value === 1) {
      allMessages.value = getLocalMessages()
      filterMessages()
    }
    finished.value = true
  } finally {
    loading.value = false
  }
}

// 获取本地消息（模拟）
function getLocalMessages() {
  const saved = localStorage.getItem('localMessages')
  if (saved) {
    try {
      return JSON.parse(saved)
    } catch (e) {
      return []
    }
  }
  return []
}

// 保存本地消息
function saveLocalMessages() {
  localStorage.setItem('localMessages', JSON.stringify(allMessages.value))
}

// 下拉刷新
async function onRefresh() {
  page.value = 1
  finished.value = false
  await loadMore()
  refreshing.value = false
}

// 过滤消息
function filterMessages() {
  if (activeTab.value === 'ALL') {
    messages.value = [...allMessages.value]
  } else if (activeTab.value === 'TASK') {
    // 任务相关消息：TASK, TASK_GRABBED, TASK_SUBMITTED
    messages.value = allMessages.value.filter(msg => 
      msg.type === 'TASK' || 
      msg.type === 'TASK_GRABBED' || 
      msg.type === 'TASK_SUBMITTED'
    )
  } else if (activeTab.value === 'ORDER') {
    // 订单相关消息：ORDER, TASK_COMPLETED
    messages.value = allMessages.value.filter(msg => 
      msg.type === 'ORDER' || 
      msg.type === 'TASK_COMPLETED' ||
      msg.type === 'PRIVATE'
    )
  } else if (activeTab.value === 'SYSTEM') {
    // 系统消息：SYSTEM, WALLET
    messages.value = allMessages.value.filter(msg => 
      msg.type === 'SYSTEM' || 
      msg.type === 'WALLET'
    )
  } else {
    messages.value = allMessages.value.filter(msg => msg.type === activeTab.value)
  }
}

// Tab 切换 - 重新从服务器加载或重新过滤
function onTabChange() {
  // 首先根据当前 Tab 过滤已加载的消息
  filterMessages()
  
  // 如果当前过滤后没有消息且服务端支持按类型过滤，可以重新加载
  // 这里我们选择客户端过滤方式，更高效
}

// 点击消息
async function handleClick(msg) {
  // 标记已读
  if (!msg.isRead) {
    try {
      await messageApi.markRead([msg.messageId || msg.id])
    } catch (error) {
      // 忽略标记已读失败
    }
    
    // 无论服务器是否成功，都更新本地状态
    const targetMsg = allMessages.value.find(m => (m.messageId || m.id) === (msg.messageId || msg.id))
    if (targetMsg) {
      targetMsg.isRead = true
    }
    msg.isRead = true
    
    // 更新未读数
    const unreadCount = allMessages.value.filter(m => !m.isRead).length
    userStore.setUnreadCount(unreadCount)
    
    // 保存到本地
    saveLocalMessages()
  }
  
  const msgType = msg.type || ''
  
  // 私聊消息 - 跳转到聊天页面
  if (msgType === 'PRIVATE') {
    // 尝试解析 JSON 获取发送者 ID
    let senderId = null
    let taskId = msg.relatedId
    
    if (msg.content && msg.content.startsWith('{')) {
      try {
        const parsed = JSON.parse(msg.content)
        senderId = parsed.senderId
        taskId = parsed.taskId || taskId
      } catch (e) {
        // 解析失败，忽略
      }
    }
    
    if (senderId) {
      router.push({
        path: '/chat',
        query: { userId: senderId, taskId }
      })
    } else {
      Toast('无法获取发送者信息')
    }
    return
  }
  
  // 任务相关消息 - 跳转到任务详情
  if (msgType === 'TASK' || msgType === 'TASK_GRABBED' || msgType === 'TASK_SUBMITTED') {
    const taskId = msg.relatedId
    if (taskId) {
      router.push(`/task/${taskId}`)
    } else {
      Toast('无法获取任务信息')
    }
    return
  }
  
  // 订单完成消息 - 跳转到订单详情
  if (msgType === 'TASK_COMPLETED' || msgType === 'ORDER') {
    const orderId = msg.relatedId
    if (orderId) {
      router.push(`/order/${orderId}`)
    } else {
      Toast('无法获取订单信息')
    }
    return
  }
  
  // 钱包消息 - 跳转到钱包页面
  if (msgType === 'WALLET') {
    router.push('/wallet')
    return
  }
  
  // 系统消息 - 显示详情弹窗
  if (msgType === 'SYSTEM') {
    Toast({
      message: parseMessageContent(msg) || '暂无更多详情',
      duration: 3000
    })
    return
  }
  
  // 其他消息类型 - 尝试跳转到关联内容
  if (msg.relatedId) {
    router.push(`/task/${msg.relatedId}`)
  } else {
    Toast('暂无详情可查看')
  }
}

// 全部已读
async function markAllRead() {
  const unreadMessages = allMessages.value.filter(m => !m.isRead)
  
  if (unreadMessages.length === 0) {
    Toast('没有未读消息')
    return
  }
  
  const unreadIds = unreadMessages.map(m => m.messageId || m.id)
  
  try {
    await messageApi.markRead(unreadIds)
  } catch (error) {
    // 忽略服务器标记已读失败
  }
  
  // 无论服务器是否成功，都更新本地状态
  allMessages.value.forEach(m => m.isRead = true)
  filterMessages()  // 重新过滤
  userStore.setUnreadCount(0)
  
  // 保存到本地
  saveLocalMessages()
  
  Toast.success('已全部标记为已读')
}

// 返回
function goBack() {
  router.back()
}

onMounted(() => {
  loadMore()
})
</script>

<style lang="scss" scoped>
.messages-page {
  min-height: 100vh;
  background: $bg-color;
  padding-bottom: env(safe-area-inset-bottom);
}

// 修复 Tabs 滚动消失问题
.sticky-tabs {
  position: sticky;
  top: 46px; // nav-bar 高度
  z-index: 99;
  background: rgba($void-light, 0.95);
  backdrop-filter: blur(20px) saturate(180%);
  -webkit-backdrop-filter: blur(20px) saturate(180%);
  border-bottom: 1px solid rgba($foreground, 0.1);

  :deep(.van-tab) {
    color: rgba($foreground, 0.6);
    font-weight: 500;
    
    &.van-tab--active {
      color: $accent-1;
      font-weight: 700;
    }
  }

  :deep(.van-tabs__nav) {
    background: transparent;
  }
}

.read-all {
  font-size: 14px;
  color: $accent-2;
  font-weight: 600;
}

.message-item {
  display: flex;
  padding: 16px;
  background: #2D1B4E; // Solid dark background
  margin-bottom: 8px; // 增加间距
  border-radius: 12px; // 圆角
  margin-left: 12px;
  margin-right: 12px;
  position: relative;
  transition: all 0.2s ease;
  border: 1px solid rgba(255, 255, 255, 0.1);
  
  &:active {
    transform: scale(0.98);
  }
  
  &.unread {
    background: #3D2B5E; // Solid dark purple
    border-color: #FF3AF2;
    box-shadow: 0 4px 12px rgba(0,0,0,0.2);
  }
  
  .icon {
    width: 44px;
    height: 44px;
    background: rgba(255,255,255, 0.1);
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 22px;
    flex-shrink: 0;
  }
  
  .content {
    flex: 1;
    margin-left: 12px;
    min-width: 0;
    
    .title {
      font-size: 15px;
      font-weight: 600;
      color: #fff; // 强制白色
      margin-bottom: 6px;
      text-shadow: 0 1px 2px rgba(0,0,0,0.5); // 增加阴影
    }
    
    .text {
      font-size: 13px;
      color: rgba(255,255,255, 0.9); // 提高亮度和对比度
      line-height: 1.5;
      margin-bottom: 6px;
    }
    
    .time {
      font-size: 12px;
      color: rgba(255,255,255, 0.6);
    }
  }
  
  .dot {
    position: absolute;
    top: 20px;
    right: 16px;
  }
}

.empty-state {
  padding: 80px 20px;
  text-align: center;
  
  .empty-icon {
    font-size: 64px;
    margin-bottom: 16px;
    animation: float 3s ease-in-out infinite;
  }
  
  .empty-text {
    color: rgba($foreground, 0.5);
    font-size: 14px;
  }
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}
</style>
