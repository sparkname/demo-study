<template>
  <div class="ai-chat-page">
    <van-nav-bar 
      title="🤖 智能客服" 
      left-arrow 
      @click-left="router.back()"
      :border="false"
    />

    <!-- 聊天区域 -->
    <div class="chat-container" ref="chatContainer">
      <!-- 欢迎消息 -->
      <div class="message-item bot">
        <div class="avatar">🤖</div>
        <div class="message-content">
          <p>您好！我是 Uni-Bounty 智能助手，有什么可以帮您的吗？</p>
          <div class="quick-questions">
            <span 
              v-for="q in quickQuestions" 
              :key="q"
              class="quick-btn"
              @click="sendMessage(q)"
            >
              {{ q }}
            </span>
          </div>
        </div>
      </div>

      <!-- 聊天记录 -->
      <div 
        v-for="(msg, index) in messages" 
        :key="index"
        class="message-item"
        :class="msg.role"
      >
        <div class="avatar">{{ msg.role === 'user' ? '👤' : '🤖' }}</div>
        <div class="message-content">
          <p v-html="formatMessage(msg.content)"></p>
          <!-- 相关问题 -->
          <div v-if="msg.relatedQuestions?.length" class="related-questions">
            <span class="related-title">您可能还想问：</span>
            <span 
              v-for="rq in msg.relatedQuestions" 
              :key="rq"
              class="related-btn"
              @click="sendMessage(rq)"
            >
              {{ rq }}
            </span>
          </div>
        </div>
      </div>

      <!-- 加载中 -->
      <div v-if="loading" class="message-item bot">
        <div class="avatar">🤖</div>
        <div class="message-content typing">
          <span class="dot"></span>
          <span class="dot"></span>
          <span class="dot"></span>
        </div>
      </div>
    </div>

    <!-- 输入区域 -->
    <div class="input-bar">
      <input 
        v-model="inputText"
        class="chat-input"
        placeholder="输入您的问题..."
        @keyup.enter="handleSend"
      />
      <button 
        class="send-btn"
        :disabled="!inputText.trim() || loading"
        @click="handleSend"
      >
        发送
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { chat } from '@/api/ai'

const router = useRouter()

const chatContainer = ref(null)
const inputText = ref('')
const messages = ref([])
const loading = ref(false)
const conversationId = ref(null)

const quickQuestions = [
  '怎么提现？',
  '钱怎么冻结了？',
  '怎么发布任务？',
  '怎么抢单？'
]

const handleSend = () => {
  if (!inputText.value.trim() || loading.value) return
  sendMessage(inputText.value.trim())
  inputText.value = ''
}

const sendMessage = async (text) => {
  // 添加用户消息
  messages.value.push({
    role: 'user',
    content: text
  })
  
  await scrollToBottom()
  loading.value = true

  try {
    const res = await chat(text, conversationId.value)
    
    if (res.success) {
      conversationId.value = res.conversationId
      messages.value.push({
        role: 'bot',
        content: res.answer,
        relatedQuestions: res.relatedQuestions
      })
    } else {
      messages.value.push({
        role: 'bot',
        content: '抱歉，我暂时无法回答这个问题。请稍后再试或联系人工客服。'
      })
    }
  } catch (e) {
    messages.value.push({
      role: 'bot',
      content: '网络异常，请检查网络后重试。'
    })
  } finally {
    loading.value = false
    await scrollToBottom()
  }
}

const scrollToBottom = async () => {
  await nextTick()
  if (chatContainer.value) {
    chatContainer.value.scrollTop = chatContainer.value.scrollHeight
  }
}

const formatMessage = (text) => {
  if (!text) return ''
  // 将换行符转换为 <br>
  return text.replace(/\n/g, '<br>')
}

onMounted(() => {
  scrollToBottom()
})
</script>

<style scoped>
.ai-chat-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: linear-gradient(135deg, #667eea10 0%, #764ba210 100%);
}

.chat-container {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  padding-bottom: 80px;
}

.message-item {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}

.message-item.user {
  flex-direction: row-reverse;
}

.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 20px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  flex-shrink: 0;
}

.message-content {
  max-width: 75%;
  padding: 12px 16px;
  border-radius: 16px;
  font-size: 14px;
  line-height: 1.6;
}

.message-item.bot .message-content {
  background: white;
  color: #333;
  border-bottom-left-radius: 4px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.message-item.user .message-content {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border-bottom-right-radius: 4px;
}

.message-content p {
  margin: 0;
}

.quick-questions,
.related-questions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.related-title {
  width: 100%;
  font-size: 12px;
  color: #999;
  margin-bottom: 4px;
}

.quick-btn,
.related-btn {
  padding: 6px 12px;
  background: linear-gradient(135deg, #667eea20 0%, #764ba220 100%);
  border: 1px solid #667eea30;
  border-radius: 16px;
  font-size: 12px;
  color: #667eea;
  cursor: pointer;
  transition: all 0.2s;
}

.quick-btn:active,
.related-btn:active {
  background: #667eea;
  color: white;
}

/* 打字动画 */
.message-content.typing {
  display: flex;
  gap: 4px;
  padding: 16px;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #667eea;
  animation: typing 1.4s infinite;
}

.dot:nth-child(2) {
  animation-delay: 0.2s;
}

.dot:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing {
  0%, 60%, 100% {
    transform: translateY(0);
    opacity: 0.6;
  }
  30% {
    transform: translateY(-8px);
    opacity: 1;
  }
}

/* 输入区域 */
.input-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: white;
  border-top: 1px solid #eee;
  z-index: 100;
}

.chat-input {
  flex: 1;
  padding: 12px 16px;
  border: 1px solid #e0e0e0;
  border-radius: 24px;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
}

.chat-input:focus {
  border-color: #667eea;
}

.send-btn {
  padding: 12px 24px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 24px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: opacity 0.2s, transform 0.2s;
}

.send-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.send-btn:active:not(:disabled) {
  transform: scale(0.95);
}
</style>
