<template>
  <div class="comment-section">
    <!-- 评论区标题 -->
    <div class="section-header">
      <h3 class="section-title">评论区</h3>
      <span class="comment-count">{{ totalCount }} 条评论</span>
    </div>

    <!-- 评论输入框 -->
    <div class="comment-input-box" v-if="userStore.isLoggedIn">
      <van-image 
        :src="userStore.userInfo?.avatar" 
        round 
        width="36" 
        height="36"
        fit="cover"
        class="avatar"
      />
      <div class="input-wrapper" @click="openInputDialog(null)">
        <span class="placeholder">写下你的评论...</span>
      </div>
    </div>
    <div v-else class="login-hint" @click="handleLoginClick">
      登录后参与评论 →
    </div>

    <!-- 评论列表 -->
    <div class="comments-list">
      <template v-if="loading && comments.length === 0">
        <div class="loading-state">
          <van-loading size="24" />
          <span>加载中...</span>
        </div>
      </template>

      <template v-else-if="comments.length === 0">
        <div class="empty-state">
          <van-icon name="comment-o" size="48" color="#D1D1D6" />
          <p>还没有评论，来抢沙发吧~</p>
        </div>
      </template>

      <template v-else>
        <!-- 根评论列表 -->
        <div 
          v-for="comment in comments" 
          :key="comment.id" 
          class="comment-item root-comment"
        >
          <van-image 
            :src="comment.avatar || defaultAvatar" 
            round 
            width="40" 
            height="40"
            fit="cover"
            class="comment-avatar"
          />
          <div class="comment-body">
            <div class="comment-header">
              <span class="nickname">{{ comment.nickname || comment.username }}</span>
              <span class="time">{{ formatTime(comment.createTime) }}</span>
            </div>
            <p class="comment-content">{{ comment.content }}</p>
            <div class="comment-actions">
              <span class="action-btn" @click="handleLike(comment)">
                <van-icon name="good-job-o" />
                <span v-if="comment.likeCount > 0">{{ comment.likeCount }}</span>
              </span>
              <span class="action-btn" @click="openInputDialog(comment)">
                <van-icon name="comment-o" />
                <span>回复</span>
              </span>
              <span 
                v-if="isMyComment(comment)" 
                class="action-btn delete" 
                @click="handleDelete(comment)"
              >
                <van-icon name="delete-o" />
              </span>
            </div>

            <!-- 子评论（嵌套回复） -->
            <div v-if="comment.children && comment.children.length > 0" class="replies-container">
              <CommentItem 
                v-for="reply in comment.children"
                :key="reply.id"
                :comment="reply"
                :depth="1"
                :maxDepth="3"
                @reply="openInputDialog"
                @like="handleLike"
                @delete="handleDelete"
                :isMyComment="isMyComment"
              />
            </div>
          </div>
        </div>

        <!-- 加载更多 -->
        <div v-if="hasMore" class="load-more" @click="loadMore">
          <span v-if="loadingMore">
            <van-loading size="14" /> 加载中...
          </span>
          <span v-else>加载更多评论</span>
        </div>
      </template>
    </div>

    <!-- 评论输入弹窗 (仿微信输入栏) -->
    <van-popup 
      v-model:show="showInputPopup" 
      position="bottom"
      :style="{ height: 'auto', background: '#F9F9F9' }"
      safe-area-inset-bottom
      @opened="$nextTick(() => $refs.inputField?.focus())"
    >
      <div class="input-popup">
        <div class="input-bar">
          <van-field
            ref="inputField"
            v-model="inputContent"
            type="textarea"
            :placeholder="replyTarget ? `回复 @${replyTarget.nickname || '用户'}...` : '说点什么...'"
            rows="1"
            :autosize="{ maxHeight: 100, minHeight: 36 }"
            class="chat-input"
            @keydown.enter.prevent="submitComment"
          />
          <div 
            class="send-btn" 
            :class="{ active: inputContent.trim() }"
            @click="submitComment"
          >
            <span v-if="!submitting">发送</span>
            <van-loading v-else type="spinner" size="14" color="currentColor" />
          </div>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, defineAsyncComponent } from 'vue'
import { showToast, showSuccessToast, showDialog } from 'vant'
import { useUserStore } from '@/stores/user'
import { taskApi } from '@/api/task'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

// 递归评论组件
const CommentItem = defineAsyncComponent(() => import('./CommentItem.vue'))

const props = defineProps({
  taskId: {
    type: [String, Number],
    required: true
  }
})

const emit = defineEmits(['commentCountChange'])

const router = useRouter()
const userStore = useUserStore()

// 状态
const loading = ref(false)
const loadingMore = ref(false)
const comments = ref([])
const totalCount = ref(0)
const currentPage = ref(1)
const pageSize = 10
const hasMore = ref(false)
const showInputPopup = ref(false)
const inputContent = ref('')
const replyTarget = ref(null)
const submitting = ref(false)

const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

// 加载评论
async function loadComments(append = false) {
  if (!append) {
    loading.value = true
  } else {
    loadingMore.value = true
  }

  try {
    const res = await taskApi.getComments(props.taskId, {
      page: currentPage.value,
      size: pageSize,
      format: 'tree' // 树形结构
    })

    if (res.success && res.data) {
      if (append) {
        comments.value.push(...(res.data.comments || []))
      } else {
        comments.value = res.data.comments || []
      }
      totalCount.value = res.data.total || 0
      hasMore.value = currentPage.value < (res.data.totalPages || 1)
      emit('commentCountChange', totalCount.value)
    }
  } catch (e) {
    console.error('加载评论失败:', e)
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

// 加载更多
function loadMore() {
  if (loadingMore.value || !hasMore.value) return
  currentPage.value++
  loadComments(true)
}

// 打开评论输入框
function openInputDialog(targetComment) {
  if (!userStore.isLoggedIn) {
    handleLoginClick()
    return
  }
  replyTarget.value = targetComment
  inputContent.value = ''
  showInputPopup.value = true
}

function closeInputDialog() {
  showInputPopup.value = false
  replyTarget.value = null
  inputContent.value = ''
}

// 提交评论
async function submitComment() {
  if (!inputContent.value.trim()) return
  
  submitting.value = true
  try {
    const res = await taskApi.addComment(props.taskId, {
      content: inputContent.value.trim(),
      parentId: replyTarget.value?.id || null
    })

    if (res.success) {
      showSuccessToast(replyTarget.value ? '回复成功' : '评论成功')
      closeInputDialog()
      // 重新加载评论
      currentPage.value = 1
      await loadComments()
    } else {
      showToast(res.message || '发送失败')
    }
  } catch (e) {
    showToast('发送失败')
  } finally {
    submitting.value = false
  }
}

// 点赞
async function handleLike(comment) {
  try {
    const res = await taskApi.likeComment(comment.id)
    if (res.success) {
      comment.likeCount = (comment.likeCount || 0) + 1
    }
  } catch (e) {
    console.error(e)
  }
}

// 删除评论
async function handleDelete(comment) {
  try {
    await showDialog({
      title: '确认删除',
      message: '确定要删除这条评论吗？',
      confirmButtonColor: '#ff3b30'
    })

    const res = await taskApi.deleteComment(comment.id)
    if (res.success) {
      showSuccessToast('删除成功')
      // 重新加载评论
      currentPage.value = 1
      await loadComments()
    } else {
      showToast(res.message || '删除失败')
    }
  } catch (e) {
    // 用户取消
  }
}

// 判断是否是自己的评论
function isMyComment(comment) {
  if (!userStore.isLoggedIn) return false
  const userId = userStore.userInfo?.id || userStore.userInfo?.userId
  return String(comment.userId) === String(userId)
}

// 处理登录点击
function handleLoginClick() {
  router.push({
    path: '/login',
    query: { redirect: window.location.pathname }
  })
}

// 格式化时间
function formatTime(time) {
  if (!time) return ''
  if (Array.isArray(time)) {
    const [year, month, day, hour = 0, minute = 0, second = 0] = time
    const date = new Date(year, month - 1, day, hour, minute, second)
    return dayjs(date).fromNow()
  }
  return dayjs(time).fromNow()
}

onMounted(() => {
  loadComments()
})
</script>

<style lang="scss" scoped>
.comment-section {
  background: #fff;
  border-radius: 16px;
  padding: 20px;
  margin-top: 16px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;

  .section-title {
    font-size: 17px;
    font-weight: 600;
    color: #1c1c1e;
  }

  .comment-count {
    font-size: 13px;
    color: #8e8e93;
  }
}

// 评论输入框
.comment-input-box {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: #f2f2f7;
  border-radius: 12px;
  margin-bottom: 20px;

  .input-wrapper {
    flex: 1;
    
    .placeholder {
      font-size: 14px;
      color: #8e8e93;
    }
  }
}

.login-hint {
  text-align: center;
  padding: 16px;
  background: #f2f2f7;
  border-radius: 12px;
  margin-bottom: 20px;
  font-size: 14px;
  color: #007aff;
  cursor: pointer;
}

// 评论列表
.comments-list {
  .loading-state,
  .empty-state {
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    padding: 40px 0;
    gap: 12px;
    color: #8e8e93;
    font-size: 14px;
  }
}

// 评论项
.comment-item {
  display: flex;
  gap: 12px;
  padding: 16px 0;
  border-bottom: 1px solid #f2f2f7;

  &:last-child {
    border-bottom: none;
  }

  .comment-avatar {
    flex-shrink: 0;
  }

  .comment-body {
    flex: 1;
    min-width: 0;

    .comment-header {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 6px;

      .nickname {
        font-size: 14px;
        font-weight: 600;
        color: #1c1c1e;
      }

      .time {
        font-size: 12px;
        color: #8e8e93;
      }
    }

    .comment-content {
      font-size: 15px;
      line-height: 1.5;
      color: #1c1c1e;
      word-break: break-word;
      margin-bottom: 8px;
    }

    .comment-actions {
      display: flex;
      gap: 20px;

      .action-btn {
        display: flex;
        align-items: center;
        gap: 4px;
        font-size: 12px;
        color: #8e8e93;
        cursor: pointer;

        &.delete {
          color: #ff3b30;
        }

        &:active {
          opacity: 0.7;
        }
      }
    }
  }
}

// 子评论容器
.replies-container {
  margin-top: 12px;
  padding-left: 8px;
  border-left: 2px solid #e5e5ea;
}

// 加载更多
.load-more {
  text-align: center;
  padding: 16px;
  font-size: 14px;
  color: #007aff;
  cursor: pointer;

  &:active {
    opacity: 0.7;
  }
}

// 输入弹窗
// 输入弹窗
.input-popup {
  padding: 8px 12px;

  .input-bar {
    display: flex;
    align-items: flex-end;
    gap: 12px;
    background: #FFFFFF;
    border-radius: 8px;
    padding: 0;
    
    .chat-input {
      flex: 1;
      padding: 10px 12px;
      background: #FFFFFF;
      border-radius: 8px;
      font-size: 15px;
      line-height: 20px;
      
      :deep(.van-field__control) {
        max-height: 100px;
      }
    }
    
    .send-btn {
      flex-shrink: 0;
      width: 60px;
      height: 36px;
      margin-bottom: 4px; // Align with input
      margin-right: 4px;
      background: #E5E5EA;
      color: #8E8E93;
      border-radius: 18px;
      font-size: 14px;
      font-weight: 600;
      display: flex;
      align-items: center;
      justify-content: center;
      transition: all 0.2s cubic-bezier(0.18, 0.89, 0.32, 1.28);
      
      &.active {
        background: #007AFF;
        color: #fff;
        transform: scale(1.05);
      }
      
      &:active {
        transform: scale(0.95);
      }
    }
  }
}
</style>
