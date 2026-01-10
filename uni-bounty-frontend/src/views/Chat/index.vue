<template>
  <div class="chat-page">
    <!-- 顶部导航 -->
      :title="chatUser.nickname || '私聊'"
      left-arrow
      @click-left="goBack"
      class="chat-nav"
    />
    
    <!-- 消息列表区域 -->
    <div ref="messageListRef" class="message-list" @scroll="handleScroll">
      <!-- 加载更多 -->
      <div v-if="hasMore" class="load-more" @click="loadMoreMessages">
        <van-loading v-if="loadingMore" size="20" />
        <span v-else>加载更早消息</span>
      </div>
      
      <!-- 消息列表 -->
      <div 
        v-for="msg in messages" 
        :key="msg.id"
        :class="['message-item', { 'mine': isMine(msg) }]"
      >
        <van-image 
          :src="isMine(msg) ? (userInfo.avatar || DEFAULT_AVATAR) : (chatUser.avatar || DEFAULT_AVATAR)"
          round
          width="36"
          height="36"
          fit="cover"
          class="avatar"
        />
        <div class="message-bubble">
          <div class="content">{{ parseContent(msg.content) }}</div>
          <div class="time">{{ formatTime(msg.createTime) }}</div>
        </div>
      </div>
      
      <!-- 空状态 -->
      <div v-if="!loading && messages.length === 0" class="empty-chat">
        <div class="icon">💬</div>
        <p>暂无消息，快开始聊天吧</p>
      </div>
    </div>
    
    <!-- 底部输入框 -->
    <div class="input-bar safe-area-bottom">
      <van-field
        v-model="inputText"
        placeholder="输入消息..."
        :border="false"
        class="message-input"
        @keyup.enter="sendMessage"
      />
      <van-button 
        type="primary" 
        size="small"
        :disabled="!inputText.trim()"
        :loading="sending"
        @click="sendMessage"
      >
        发送
      </van-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Toast } from 'vant'
import { useUserStore } from '@/stores/user'
import { messageApi } from '@/api/message'
import { userApi } from '@/api/user'
import { DEFAULT_AVATAR } from '@/utils/constants'
import dayjs from 'dayjs'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 状态
const loading = ref(true)
const loadingMore = ref(false)
const hasMore = ref(true)
const sending = ref(false)
const messages = ref([])
const inputText = ref('')
const chatUser = ref({})
const messageListRef = ref(null)
const page = ref(1)
const pollingTimer = ref(null)

// 当前用户信息
const currentUserId = computed(() => userStore.userInfo?.userId || userStore.userInfo?.id)
const userInfo = computed(() => userStore.userInfo)

// 格式化时间
function formatTime(time) {
  if (!time) return ''
  const now = dayjs()
  const msgTime = dayjs(time)
  
  if (now.isSame(msgTime, 'day')) {
    return msgTime.format('HH:mm')
  } else if (now.subtract(1, 'day').isSame(msgTime, 'day')) {
    return '昨天 ' + msgTime.format('HH:mm')
  } else {
    return msgTime.format('MM-DD HH:mm')
  }
}

// 解析消息内容（处理 JSON 格式）
function parseContent(content) {
  if (!content) return ''
  
  // 如果内容是 JSON 格式，尝试解析
  if (typeof content === 'string' && content.startsWith('{')) {
    try {
      const parsed = JSON.parse(content)
      return parsed.content || parsed.text || parsed.message || content
    } catch (e) {
      // 解析失败，返回原始内容
    }
  }
  
  return content
}

// 判断消息是否是自己发送的
function isMine(msg) {
  const myId = currentUserId.value
  if (!myId) return false
  
  // 优先使用直接的 senderId
  if (msg.senderId !== undefined && msg.senderId !== null) {
    return String(msg.senderId) === String(myId)
  }
  
  // 尝试从 JSON content 中提取 senderId
  if (msg.content && typeof msg.content === 'string' && msg.content.startsWith('{')) {
    try {
      const parsed = JSON.parse(msg.content)
      if (parsed.senderId !== undefined) {
        return String(parsed.senderId) === String(myId)
      }
    } catch (e) {
      // 忽略解析错误
    }
  }
  
  // 如果是本地生成的消息，检查 fromUserId
  if (msg.fromUserId !== undefined) {
    return String(msg.fromUserId) === String(myId)
  }
  
  return false
}

// 加载聊天对象信息
async function loadChatUser() {
  const targetUserId = route.query.userId
  if (!targetUserId) {
    Toast.fail('无效的聊天对象')
    router.back()
    return
  }
  
  // 不能给自己发私信
  if (String(targetUserId) === String(currentUserId.value)) {
    Toast.fail('不能给自己发私信哦')
    router.back()
    return
  }
  
  try {
    const res = await userApi.getUserById(targetUserId)
    if (res.code === 200 && res.data) {
      chatUser.value = {
        id: res.data.id || res.data.userId || targetUserId,
        nickname: res.data.nickname || res.data.username || ('用户' + targetUserId),
        avatar: res.data.avatar || DEFAULT_AVATAR
      }
    } else {
      // 使用默认信息
      chatUser.value = {
        id: targetUserId,
        nickname: '用户' + targetUserId,
        avatar: DEFAULT_AVATAR
      }
    }
  } catch (error) {
    // 使用默认信息
    chatUser.value = {
      id: targetUserId,
      nickname: '用户' + targetUserId,
      avatar: DEFAULT_AVATAR
    }
  }
}

// 获取本地消息存储key
function getConversationKey(userId1, userId2) {
  const ids = [String(userId1), String(userId2)].sort()
  return `chat_${ids[0]}_${ids[1]}`
}

// 加载本地消息
function loadLocalMessages(targetUserId) {
  const key = getConversationKey(currentUserId.value, targetUserId)
  const saved = localStorage.getItem(key)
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
function saveLocalMessages(targetUserId, msgs) {
  const key = getConversationKey(currentUserId.value, targetUserId)
  localStorage.setItem(key, JSON.stringify(msgs))
}

// 加载消息历史
async function loadMessages() {
  loading.value = true
  
  try {
    const targetUserId = route.query.userId
    if (!targetUserId) {
      loading.value = false
      return
    }
    
    // 先尝试从服务器加载
    const res = await messageApi.getConversation({
      targetUserId,
      page: 1,
      pageSize: 50
    })
    
    if (res.code === 200 && res.data) {
      let serverMessages = []
      // 兼容多种返回格式
      if (Array.isArray(res.data)) {
        serverMessages = res.data
      } else if (res.data.list && Array.isArray(res.data.list)) {
        serverMessages = res.data.list
      } else if (res.data.records && Array.isArray(res.data.records)) {
        serverMessages = res.data.records
      }
      
      // 合并本地消息
      const localMessages = loadLocalMessages(targetUserId)
      const allMessages = [...serverMessages]
      
      // 添加本地消息（去重）
      localMessages.forEach(localMsg => {
        const exists = allMessages.find(m => 
          m.id === localMsg.id || 
          (m.createTime === localMsg.createTime && m.content === localMsg.content)
        )
        if (!exists) {
          allMessages.push(localMsg)
        }
      })
      
      // 按时间排序
      allMessages.sort((a, b) => {
        const timeA = new Date(a.createTime).getTime() || 0
        const timeB = new Date(b.createTime).getTime() || 0
        return timeA - timeB
      })
      
      messages.value = allMessages
      hasMore.value = serverMessages.length >= 50
    } else {
      // 服务器加载失败，使用本地消息
      messages.value = loadLocalMessages(targetUserId)
      hasMore.value = false
    }
  } catch (error) {
    // 服务器加载失败，使用本地消息
    const targetUserId = route.query.userId
    messages.value = loadLocalMessages(targetUserId)
    hasMore.value = false
  } finally {
    loading.value = false
    scrollToBottom()
  }
}

// 加载更多消息
async function loadMoreMessages() {
  if (loadingMore.value || !hasMore.value) return
  
  loadingMore.value = true
  page.value++
  
  try {
    const targetUserId = route.query.userId
    const res = await messageApi.getConversation({
      targetUserId,
      page: page.value,
      pageSize: 50
    })
    
    if (res.code === 200) {
      const newMessages = res.data?.list || res.data || []
      messages.value = [...newMessages, ...messages.value]
      hasMore.value = newMessages.length >= 50
    }
  } catch (error) {
    // 忽略加载更多失败
  } finally {
    loadingMore.value = false
  }
}

// 发送消息
async function sendMessage() {
  const content = inputText.value.trim()
  if (!content || sending.value) return
  
  const myId = currentUserId.value
  if (!myId) {
    Toast.fail('请先登录')
    return
  }
  
  sending.value = true
  
  const targetUserId = route.query.userId
  const taskId = route.query.taskId
  
  // 创建新消息对象（与后端返回格式保持一致）
  const newMessage = {
    id: 'local_' + Date.now(),
    senderId: myId,
    receiverId: parseInt(targetUserId),
    taskId: taskId ? parseInt(taskId) : null,
    content: content,
    createTime: new Date().toISOString(),
    isLocal: true  // 标记为本地消息
  }
  
  // 先添加到消息列表（乐观更新）
  messages.value.push(newMessage)
  inputText.value = ''
  scrollToBottom()
  
  try {
    // 尝试发送到服务器
    const res = await messageApi.sendPrivateMessage({
      targetUserId: parseInt(targetUserId),
      taskId: taskId ? parseInt(taskId) : null,
      content
    })
    
    if (res.code === 200 && res.data) {
      // 使用服务器返回的消息ID更新本地消息
      const localMsgIndex = messages.value.findIndex(m => m.id === newMessage.id)
      if (localMsgIndex > -1 && res.data.id) {
        messages.value[localMsgIndex].id = res.data.id
        messages.value[localMsgIndex].isLocal = false
      }
    }
  } catch (error) {
    // 发送失败，消息保留在本地
  }
  
  // 保存到本地存储
  saveLocalMessages(targetUserId, messages.value)
  
  sending.value = false
}

// 滚动到底部
function scrollToBottom() {
  nextTick(() => {
    if (messageListRef.value) {
      messageListRef.value.scrollTop = messageListRef.value.scrollHeight
    }
  })
}

// 处理滚动
function handleScroll(e) {
  // 滚动到顶部时加载更多
  if (e.target.scrollTop === 0 && hasMore.value && !loadingMore.value) {
    loadMoreMessages()
  }
}

// 轮询新消息
function startPolling() {
  pollingTimer.value = setInterval(async () => {
    try {
      const targetUserId = route.query.userId
      const res = await messageApi.getConversation({
        targetUserId,
        page: 1,
        pageSize: 10
      })
      
      if (res.code === 200) {
        const newMessages = res.data?.list || res.data || []
        // 合并新消息
        newMessages.forEach(msg => {
          if (!messages.value.find(m => m.id === msg.id)) {
            messages.value.push(msg)
          }
        })
      }
    } catch (error) {
      // 忽略轮询错误
    }
  }, 5000) // 每5秒轮询一次
}

function stopPolling() {
  if (pollingTimer.value) {
    clearInterval(pollingTimer.value)
    pollingTimer.value = null
  }
}

// 返回
function goBack() {
  router.back()
}

onMounted(async () => {
  await loadChatUser()
  await loadMessages()
  startPolling()
})

onUnmounted(() => {
  stopPolling()
})
</script>

<style lang="scss" scoped>
.chat-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: $void;
  position: relative;
  
  // Background Pattern
  &::before {
    content: '';
    position: absolute;
    top: 0; left: 0; right: 0; bottom: 0;
    @include pattern-dots($accent-5, 20px);
    opacity: 0.05;
    pointer-events: none;
  }
}

.chat-nav {
  background: rgba($void-light, 0.9);
  backdrop-filter: blur(20px);
  border-bottom: 1px solid rgba($foreground, 0.1);
  
  :deep(.van-nav-bar__title) {
    color: $foreground;
    font-family: $font-heading;
    font-weight: 700;
  }
  :deep(.van-icon) {
    color: $foreground;
  }
}

.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  
  .load-more {
    text-align: center;
    padding: 12px;
    color: rgba($foreground, 0.4);
    font-size: 12px;
  }
}

.message-item {
  display: flex;
  align-items: flex-start;
  animation: slideUp 0.3s ease-out;
  
  .avatar {
    flex-shrink: 0;
    border: 2px solid $accent-2;
    box-shadow: 0 0 10px rgba($accent-2, 0.3);
  }
  
  .message-bubble {
    max-width: 75%;
    margin-left: 12px;
    position: relative;
    
    .content {
      background: rgba($void-light, 0.8);
      backdrop-filter: blur(10px);
      padding: 12px 16px;
      border-radius: 0 20px 20px 20px;
      font-size: 15px;
      line-height: 1.6;
      word-break: break-word;
      color: $foreground;
      border: 1px solid rgba($foreground, 0.1);
      box-shadow: $shadow-sm;
    }
    
    .time {
      font-size: 10px;
      color: rgba($foreground, 0.4);
      margin-top: 6px;
      margin-left: 4px;
    }
  }
  
  // My Messages
  &.mine {
    flex-direction: row-reverse;
    
    .avatar {
      border-color: $accent-1;
      box-shadow: 0 0 10px rgba($accent-1, 0.3);
    }
    
    .message-bubble {
      margin-left: 0;
      margin-right: 12px;
      
      .content {
        background: linear-gradient(135deg, $accent-1, darken($accent-1, 15%));
        color: #fff;
        border-radius: 20px 0 20px 20px;
        border: none;
        box-shadow: 0 4px 12px rgba($accent-1, 0.3);
      }
      
      .time {
        text-align: right;
        margin-right: 4px;
      }
    }
  }
}

.empty-chat {
  text-align: center;
  padding: 60px 20px;
  
  .icon {
    font-size: 64px;
    margin-bottom: 24px;
    animation: float 3s ease-in-out infinite;
  }
  
  p {
    color: rgba($foreground, 0.5);
    font-size: 16px;
  }
}

.input-bar {
  display: flex;
  align-items: center;
  padding: 12px 16px;
  background: rgba($void-light, 0.9);
  backdrop-filter: blur(20px);
  border-top: 1px solid rgba($foreground, 0.1);
  gap: 12px;
  
  .message-input {
    flex: 1;
    background: rgba($foreground, 0.1);
    border-radius: 24px;
    padding: 8px 20px;
    
    :deep(.van-field__control) {
      font-size: 15px;
      color: $foreground;
      
      &::placeholder {
        color: rgba($foreground, 0.4);
      }
    }
  }
  
  .van-button {
    border-radius: 24px;
    padding: 0 24px;
    background: $accent-2;
    border: none;
    color: $void;
    font-weight: 700;
    transition: all 0.2s;
    
    &:disabled {
      background: rgba($foreground, 0.2);
      color: rgba($foreground, 0.5);
    }
    
    &:not(:disabled):active {
      transform: scale(0.95);
    }
  }
}

.safe-area-bottom {
  padding-bottom: calc(12px + env(safe-area-inset-bottom, 0px));
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}
</style>
