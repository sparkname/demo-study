<template>
  <div class="task-detail">
    <!-- 加载骨架屏 -->
    <template v-if="loading">
      <TaskDetailSkeleton />
    </template>
    
    <template v-else-if="task">
      <!-- 顶部地图区域 -->
      <div class="map-section">
        <van-nav-bar
          left-arrow
          @click-left="goBack"
          :border="false"
          class="nav-bar glass-nav"
        />
        <div class="map-placeholder">
          <div class="map-points glass-card">
            <div class="point start">
              <span class="marker-dot dot-start"></span>
              <span class="name">{{ parseLocation(task.location).start }}</span>
            </div>
            <div class="route-line">
              <span class="distance-pill">{{ parseLocation(task.location).distance }}</span>
            </div>
            <div class="point end">
              <span class="marker-dot dot-end"></span>
              <span class="name">{{ parseLocation(task.location).end }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 任务信息 -->
      <div class="info-container">
        <!-- 核心信息卡片 -->
        <div class="main-card card">
           <div class="card-header-row">
             <div class="category-pill">
               <span class="icon">{{ categoryIcon }}</span>
               <span class="text">{{ categoryName }}</span>
             </div>
             <span :class="['status-badge', `status-${task.status}`]">
               {{ statusText }}
             </span>
           </div>
           
           <h2 class="task-title">{{ task.title }}</h2>
           
           <div class="bounty-row">
             <div class="price-tag">
               <span class="symbol">¥</span>
               <span class="value">{{ formatBounty(task.bounty) }}</span>
             </div>
             <div class="pub-time">发布于 {{ formatTime(task.publishTime || task.createTime) }}</div>
           </div>
        </div>

        <!-- 描述卡片 -->
        <div class="desc-card card">
          <h3 class="section-title">任务描述</h3>
          <p class="description">{{ task.description }}</p>
          
          <!-- 图片 -->
          <div v-if="taskImages.length" class="images-grid">
            <van-image
              v-for="(img, index) in taskImages"
              :key="index"
              :src="img"
              fit="cover"
              radius="12"
              class="task-img"
              @click="previewImage(index)"
            />
          </div>

          <!-- 标签 -->
          <div v-if="task.tags?.length" class="tags-row">
            <span 
              v-for="tag in task.tags" 
              :key="tag" 
              class="ios-tag"
            >
              # {{ tag }}
            </span>
          </div>
        </div>

        <!-- 发布者信息 -->
        <div class="publisher-card card">
          <div class="p-left">
            <van-image 
              :src="task.publisher?.avatar" 
              round 
              width="50" 
              height="50"
              fit="cover"
            />
            <div class="p-info">
              <div class="p-name">{{ task.publisher?.nickname }}</div>
              <div class="p-credit">
                <van-icon name="star" color="#FF9500" size="12" />
                <span>{{ task.publisher?.creditScore }} 信誉分</span>
              </div>
            </div>
          </div>
          <div class="p-right">
            <div class="stat-pill">
               <span>已发 {{ task.publisher?.publishCount }}</span>
            </div>
          </div>
        </div>

        <!-- 元数据 -->
        <div class="meta-card card">
          <div class="meta-row">
            <span>浏览量</span>
            <span>{{ task.viewCount || 0 }}</span>
          </div>
          <div v-if="task.expireTime || task.deadline" class="meta-row">
             <span>截止时间</span>
             <span>{{ formatTime(task.expireTime || task.deadline) }}</span>
          </div>
        </div>

        <!-- 评论区 -->
        <CommentSection 
          :taskId="task.id || task.taskId" 
          @commentCountChange="onCommentCountChange"
        />
      </div>

      <!-- 底部操作栏 -->
      <div class="action-bar glass-effect safe-area-bottom">
        <div class="icon-actions">
          <div class="action-btn" @click="handleFavorite">
            <div :class="['icon-circle', { 'favorited': isFavorited }]">
              <van-icon :name="isFavorited ? 'star' : 'star-o'" :color="isFavorited ? '#FF9500' : ''" />
            </div>
            <span>{{ isFavorited ? '已收藏' : '收藏' }}</span>
          </div>
          <div class="action-btn" @click="handleChat">
            <div class="icon-circle"><van-icon name="chat-o" /></div>
            <span>私聊</span>
          </div>
          <div class="action-btn" @click="handleShare">
            <div class="icon-circle"><van-icon name="share-o" /></div>
            <span>分享</span>
          </div>
          <div v-if="!isMyTask" class="action-btn" @click="handleReport">
            <div class="icon-circle"><van-icon name="warning-o" /></div>
            <span>举报</span>
          </div>
        </div>
        
        <button 
          :class="['grab-btn', {
            'btn-loading': isGrabbing,
            'btn-disabled': !canGrab && userStore.isLoggedIn,
            'btn-grabbed': isGrabbed
          }]"
          :disabled="isGrabbing"
          @click="handleGrab"
        >
          <template v-if="isGrabbing">
            <van-loading type="spinner" size="20" color="#fff" />
          </template>
          <template v-else-if="isGrabbed">
            <span>已被抢走</span>
          </template>
          <template v-else-if="isMyTask">
             <span>管理我的任务</span>
          </template>
          <template v-else-if="!taskAvailable">
            <span>{{ task.cannotGrabReason || '任务已结束' }}</span>
          </template>
          <template v-else>
            <span>立即抢单</span>
          </template>
        </button>
      </div>

      <!-- 成功动画遮罩 -->
      <transition name="fade">
        <div v-if="showSuccess" class="success-overlay">
          <SuccessAnimation @complete="onSuccessComplete" />
        </div>
      </transition>
    </template>

    <!-- 图片预览 -->
    <van-image-preview 
      v-model:show="showPreview" 
      :images="task?.images || []"
      :start-position="previewIndex"
    />

    <!-- 举报弹窗 -->
    <ReportPopup
      v-model="showReportPopup"
      targetType="TASK"
      :targetId="task?.id || task?.taskId"
      @success="onReportSuccess"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast, showLoadingToast, showSuccessToast, showFailToast, closeToast, showConfirmDialog } from 'vant'
import { useUserStore } from '@/stores/user'
import { taskApi } from '@/api/task'
import { useDebounceFn } from '@vueuse/core'
import dayjs from 'dayjs'
import TaskDetailSkeleton from './components/TaskDetailSkeleton.vue'
import SuccessAnimation from '@/components/SuccessAnimation.vue'
import CommentSection from '@/components/CommentSection.vue'
import ReportPopup from '@/components/ReportPopup.vue'
import { favoriteApi } from '@/api/favorite'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 状态
const loading = ref(true)
const task = ref(null)
const isGrabbing = ref(false)
const isGrabbed = ref(false)
const showSuccess = ref(false)
const showPreview = ref(false)
const previewIndex = ref(0)
const commentCount = ref(0)
const isFavorited = ref(false)
const favoriteLoading = ref(false)
const showReportPopup = ref(false)

// 评论数变化回调
function onCommentCountChange(count) {
  commentCount.value = count
}

// 检查收藏状态
async function checkFavoriteStatus() {
  if (!task.value) return
  try {
    const res = await favoriteApi.check(task.value.id || task.value.taskId)
    if (res.success) {
      isFavorited.value = res.favorited
    }
  } catch (e) {
    console.error(e)
  }
}

// 切换收藏
async function handleFavorite() {
  if (!userStore.isLoggedIn) {
    showToast('请先登录')
    return
  }
  if (favoriteLoading.value) return
  
  favoriteLoading.value = true
  try {
    const taskId = task.value.id || task.value.taskId
    const res = await favoriteApi.toggle(taskId)
    
    if (res.success) {
      isFavorited.value = res.favorited
      showToast(res.message)
      // 触感反馈
      if (navigator.vibrate) {
        navigator.vibrate(30)
      }
    } else {
      showToast(res.message || '操作失败')
    }
  } catch (e) {
    showToast('操作失败')
  } finally {
    favoriteLoading.value = false
  }
}

// 计算属性
const canGrab = computed(() => {
  if (!task.value) return false
  if (isGrabbing.value) return false
  if (isGrabbed.value) return false
  
  // 兼容数字状态(0)和字符串状态('OPEN', 'WAITING')
  const status = task.value.status
  const statusCode = task.value.statusCode
  
  // 检查任务是否处于可抢单状态
  const isWaiting = status === 0 || status === '0' || 
                    status === 'OPEN' || status === 'WAITING' || 
                    statusCode === 'WAITING' || statusCode === 'OPEN'
  
  if (!isWaiting) {
    return false
  }
  
  // 检查登录状态
  if (!userStore.isLoggedIn) {
    return true  // 未登录也显示按钮，点击后提示登录
  }
  
  // 获取当前用户ID（兼容多种格式）
  const currentUserId = userStore.userInfo?.userId || userStore.userInfo?.id
  const publisherId = task.value.publisherId || task.value.publisher?.id || task.value.publisher?.userId
  
  // 不能抢自己发布的任务
  if (currentUserId && publisherId && String(currentUserId) === String(publisherId)) {
    return false
  }
  
  return true
})

// 判断是否是自己发布的任务
const isMyTask = computed(() => {
  if (!task.value || !userStore.isLoggedIn) return false
  const currentUserId = userStore.userInfo?.userId || userStore.userInfo?.id
  const publisherId = task.value.publisherId || task.value.publisher?.id || task.value.publisher?.userId
  return currentUserId && publisherId && String(currentUserId) === String(publisherId)
})

// 判断任务是否可接（状态是否为待接）
const taskAvailable = computed(() => {
  if (!task.value) return false
  const status = task.value.status
  const statusCode = task.value.statusCode
  return status === 0 || status === '0' || 
         status === 'OPEN' || status === 'WAITING' || 
         statusCode === 'WAITING' || statusCode === 'OPEN'
})

const statusText = computed(() => {
  // 兼容数字和字符串状态
  const status = task.value?.status
  const statusCode = task.value?.statusCode
  
  // 数字状态映射
  const numStatusMap = {
    0: '招募中',
    1: '进行中',
    2: '待验收',
    3: '已完成',
    4: '已取消'
  }
  
  // 字符串状态映射
  const strStatusMap = {
    OPEN: '招募中',
    WAITING: '招募中',
    GRABBED: '已接单',
    IN_PROGRESS: '进行中',
    PENDING_REVIEW: '待验收',
    COMPLETED: '已完成',
    CANCELLED: '已取消'
  }
  
  if (typeof status === 'number') {
    return numStatusMap[status] || ''
  }
  return strStatusMap[statusCode] || strStatusMap[status] || ''
})

// 分类名称
const categoryName = computed(() => {
  const categoryMap = {
    DELIVERY: '代取快递',
    EXPRESS: '代取快递',
    ERRAND: '代跑腿',
    FOOD: '代买食物',
    PRINT: '代打印',
    TUTOR: '代辅导',
    OTHER: '其他'
  }
  return categoryMap[task.value?.category] || task.value?.category || '其他'
})

const categoryIcon = computed(() => {
  const icons = {
    EXPRESS: '📦',
    DELIVERY: '📦',
    FOOD: '☕️',
    ERRAND: '🏃',
    PRINT: '🖨️',
    TUTOR: '📚',
    OTHER: '📋'
  }
  return icons[task.value?.category] || '📋'
})

// 解析任务图片（兼容 images 数组和 imageUrl 字符串）
const taskImages = computed(() => {
  if (!task.value) return []
  if (task.value.images && Array.isArray(task.value.images)) {
    return task.value.images
  }
  if (task.value.imageUrl) {
    // imageUrl 可能是逗号分隔的多个URL
    return task.value.imageUrl.split(',').filter(url => url.trim())
  }
  return []
})

// 解析 location 字符串为结构化数据
function parseLocation(location) {
  if (!location) return { start: '未指定', end: '', distance: '' }
  if (typeof location === 'object') {
    return {
      start: location.startPoint?.name || location.start || '',
      end: location.endPoint?.name || location.end || '',
      distance: location.distance ? `${location.distance}m` : ''
    }
  }
  // 字符串格式：如 "菜鸟驿站 -> 3号宿舍楼"
  const parts = location.split(/\s*->\s*|\s*→\s*|\s*到\s*/)
  if (parts.length >= 2) {
    return {
      start: parts[0].trim(),
      end: parts[1].trim(),
      distance: ''
    }
  }
  return { start: location, end: '', distance: '' }
}

// 获取任务详情
async function fetchTaskDetail() {
  loading.value = true
  try {
    const res = await taskApi.getDetail(route.params.id)
    if (res.code === 200) {
      task.value = res.data
    } else {
      showFailToast(res.message || '任务不存在')
      router.back()
    }
  } catch (error) {
    showFailToast('加载失败')
  } finally {
    loading.value = false
  }
}

// 网络请求完成后检查收藏状态
async function onTaskLoaded() {
  if (userStore.isLoggedIn && task.value) {
    await checkFavoriteStatus()
  }
}

// 抢单核心逻辑 (防抖处理)
const handleGrab = useDebounceFn(async () => {
  // 检查登录状态
  if (!userStore.isLoggedIn) {
    showConfirmDialog({
      title: '需要登录',
      message: '请先登录后再抢单',
      confirmButtonText: '去登录',
      confirmButtonColor: '#007AFF'
    }).then(() => {
      router.push({
        path: '/login',
        query: { redirect: route.fullPath }
      })
    }).catch(() => {})
    return
  }

  // 防止重复点击
  if (isGrabbing.value || !canGrab.value) return

  isGrabbing.value = true

  // 触感反馈
  if (navigator.vibrate) {
    navigator.vibrate(50)
  }
  
  // 显示抢单中提示
  showLoadingToast({
    message: '抢单中...',
    forbidClick: true,
    duration: 0
  })

  try {
    // 兼容 taskId 和 id 两种字段名
    const taskId = task.value.taskId || task.value.id
    const res = await taskApi.grab(taskId)

    // 兼容多种成功响应格式
    // 后端返回格式: { success: true/false, message: "..." } 或 { code: 200, ... }
    const isSuccess = res && (res.code === 200 || res.success === true)
    
    if (isSuccess) {
      // 清除loading提示
      closeToast()
      
      // 成功！播放动画
      showSuccess.value = true
      
      // 震动反馈
      if (navigator.vibrate) {
        navigator.vibrate([100, 50, 100])
      }
      
    } else if (res && res.code === 429) {
      // Sentinel 限流
      showFailToast('当前抢单人数过多，请重试')
    } else if (res && res.code === 401) {
      // 未登录
      showFailToast('请先登录')
      router.push({
        path: '/login',
        query: { redirect: route.fullPath }
      })
    } else {
      // 其他失败
      const errorMsg = res?.message || res?.msg || '手慢了，已被抢走'
      showFailToast(errorMsg)
      // 如果任务已被抢走，更新状态
      if (errorMsg.includes('已被') || errorMsg.includes('不能抢')) {
        isGrabbed.value = true
      }
    }
  } catch (error) {
    if (error?.code === 401) {
      showFailToast('请先登录')
    } else {
      showFailToast('网络开小差了')
    }
  } finally {
    isGrabbing.value = false
  }
}, 1000, { leading: true, trailing: false })

// 成功动画完成
function onSuccessComplete() {
  showSuccess.value = false
  showSuccessToast('恭喜！抢单成功 🎉')
  
  // 跳转到订单详情
  setTimeout(() => {
    router.replace('/orders')
  }, 500)
}

// 私聊
function handleChat() {
  if (!userStore.isLoggedIn) {
    showToast('请先登录')
    return
  }
  
  const publisherId = task.value?.publisherId || task.value?.publisher?.id
  
  // 检查是否是自己发布的任务
  if (publisherId && String(publisherId) === String(userStore.userInfo?.id)) {
    showToast('这是你自己发布的任务哦')
    return
  }
  
  // 跳转到私聊页面
  if (publisherId) {
    router.push({
      path: '/chat',
      query: { 
        userId: publisherId,
        taskId: task.value.taskId || task.value.id
      }
    })
  } else {
    showToast('无法获取发布者信息')
  }
}

// 分享
function handleShare() {
  if (navigator.share) {
    navigator.share({
      title: task.value.title,
      text: `赏金 ¥${task.value.bounty}`,
      url: window.location.href
    })
  } else {
    showToast('已复制链接')
  }
}

// 举报
function handleReport() {
  if (!userStore.isLoggedIn) {
    showToast('请先登录')
    return
  }
  showReportPopup.value = true
}

// 举报成功回调
function onReportSuccess() {
  showSuccessToast('举报已提交')
}

// 预览图片
function previewImage(index) {
  previewIndex.value = index
  showPreview.value = true
}

// 返回
function goBack() {
  router.back()
}

// 格式化赏金
function formatBounty(amount) {
  return Number(amount).toFixed(1)
}

// 格式化时间（兼容多种格式）
function formatTime(time) {
  if (!time) return ''
  // 处理后端返回的 LocalDateTime 数组格式 [2025, 12, 27, 14, 30, 0]
  if (Array.isArray(time)) {
    const [year, month, day, hour = 0, minute = 0] = time
    return `${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')} ${String(hour).padStart(2, '0')}:${String(minute).padStart(2, '0')}`
  }
  // 处理 ISO 字符串或其他格式
  return dayjs(time).format('MM-DD HH:mm')
}

onMounted(() => {
  fetchTaskDetail().then(() => {
    onTaskLoaded()
  })
})
</script>

<style lang="scss" scoped>
.task-detail {
  min-height: 100vh;
  background: $void;
  padding-bottom: 90px;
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

// 导航栏
.nav-bar {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  z-index: 10;
  background: transparent !important;
  
  :deep(.van-nav-bar__arrow) {
    color: #000;
    font-size: 22px;
    background: rgba(255,255,255,0.5);
    border-radius: 50%;
    padding: 4px;
    width: 32px;
    height: 32px;
  }
}

// 地图区域 (Apple Maps Style)
.map-section {
  position: relative;
  height: 240px;
  height: 240px;
  background: #2c2c2e; // Dark gray
  // grid pattern
  background-image: 
    linear-gradient(#3a3a3c 1px, transparent 1px),
    linear-gradient(90deg, #3a3a3c 1px, transparent 1px);
  background-size: 40px 40px;
  
  .map-placeholder {
    height: 100%;
    display: flex;
    align-items: center;
    justify-content: center;
    padding-top: 40px;
  }
  
  .map-points {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 16px 24px;
    border-radius: 20px;
    min-width: 280px;
    background: rgba(255, 255, 255, 0.9);
    
    .point {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 6px;
      
      .marker-dot {
        width: 16px;
        height: 16px;
        border-radius: 50%;
        border: 3px solid #fff;
        box-shadow: 0 2px 4px rgba(0,0,0,0.2);
        
        &.dot-start { background: $success-color; }
        &.dot-end { background: $danger-color; }
      }
      
      .name {
        font-size: 13px;
        font-weight: 600;
        color: $text-primary;
        max-width: 80px;
        text-align: center;
      }
    }
    
    .route-line {
      flex: 1;
      height: 2px;
      background: #D1D1D6;
      position: relative;
      margin: 0 8px;
      top: -10px;
      
      .distance-pill {
        position: absolute;
        top: -10px;
        left: 50%;
        transform: translateX(-50%);
        background: $accent-1;
        color: #fff;
        font-size: 10px;
        padding: 4px 10px;
        border-radius: 10px;
        white-space: nowrap;
        box-shadow: 0 2px 8px rgba(0,0,0,0.3);
      }
    }
  }
}

// 内容容器
.info-container {
  padding: 0 16px;
  margin-top: -30px;
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

// 核心信息卡片
.main-card {
  padding: 24px;
  background: rgba($void-light, 0.6);
  backdrop-filter: blur(20px);
  border: 1px solid rgba($foreground, 0.1);
  border-radius: $radius-xl;
  box-shadow: 0 4px 20px rgba(0,0,0,0.2);
  
  .card-header-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 12px;
    
    .category-pill {
      display: flex;
      align-items: center;
      gap: 6px;
      background: #F2F2F7;
      padding: 4px 12px;
      border-radius: 999px;
      
      .icon { font-size: 16px; }
      .text { font-size: 13px; color: $text-secondary; font-weight: 500; }
    }
    
    .status-badge {
      font-size: 12px;
      font-weight: 700;
      color: $accent-2;
    }
  }
  
  .task-title {
    font-size: 24px;
    font-weight: 800;
    line-height: 1.3;
    margin-bottom: 20px;
    background: linear-gradient(135deg, #fff, rgba(255,255,255,0.8));
    -webkit-background-clip: text;
    background-clip: text;
    -webkit-text-fill-color: transparent;
  }
  
  .bounty-row {
    display: flex;
    justify-content: space-between;
    align-items: flex-end;
    
    .price-tag {
      color: $accent-3;
      text-shadow: 0 0 10px rgba($accent-3, 0.4);
      
      .symbol { font-size: 18px; font-weight: 600; margin-right: 2px; }
      .value { font-size: 32px; font-weight: 700; font-family: $font-family-number; letter-spacing: -1px; }
    }
    
    .pub-time {
      font-size: 12px;
      color: $text-tertiary;
      margin-bottom: 6px;
    }
  }
}

// 描述卡片
.desc-card {
  padding: 24px;
  background: rgba($void-light, 0.6);
  backdrop-filter: blur(20px);
  border: 1px solid rgba($foreground, 0.1);
  border-radius: $radius-xl;
  
  .section-title {
    font-size: 17px;
    font-weight: 600;
    margin-bottom: 12px;
  }
  
  .description {
    font-size: 15px;
    line-height: 1.6;
    color: $text-secondary;
    white-space: pre-wrap;
    margin-bottom: 16px;
  }
  
  .images-grid {
    display: grid;
    grid-template-columns: repeat(3, 1fr);
    gap: 8px;
    margin-bottom: 16px;
    
    .task-img {
       aspect-ratio: 1;
    }
  }
  
  .tags-row {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
    
    .ios-tag {
      font-size: 13px;
      color: $primary-color;
      background: rgba(0, 122, 255, 0.1);
      padding: 4px 10px;
      border-radius: 6px;
    }
  }
}

// 发布者卡
.publisher-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  background: rgba($void-light, 0.6);
  backdrop-filter: blur(20px);
  border: 1px solid rgba($foreground, 0.1);
  border-radius: $radius-xl;
  
  .p-left {
    display: flex;
    align-items: center;
    gap: 12px;
    
    .p-info {
      .p-name { font-size: 16px; font-weight: 600; margin-bottom: 4px; }
      .p-credit { 
        display: flex; 
        align-items: center; 
        gap: 4px; 
        font-size: 12px; 
        color: $text-secondary; 
      }
    }
  }
  
  .p-right {
    .stat-pill {
      background: #F2F2F7;
      padding: 4px 10px;
      border-radius: 8px;
      font-size: 12px;
      color: $text-secondary;
    }
  }
}

// 元数据卡
.meta-card {
  padding: 0 24px; // remove top/bottom padding for list look
  background: rgba($void-light, 0.6);
  backdrop-filter: blur(20px);
  border: 1px solid rgba($foreground, 0.1);
  border-radius: $radius-xl;
  
  .meta-row {
    display: flex;
    justify-content: space-between;
    padding: 16px 0;
    font-size: 14px;
    border-bottom: 1px solid $border-color;
    
    &:last-child { border-bottom: none; }
    
    span:first-child { color: $text-secondary; }
    span:last-child { color: $text-primary; font-weight: 500; }
  }
}

// 底部操作栏
.action-bar {
  position: fixed;
  bottom: 0;
  background: rgba($void-light, 0.9);
  backdrop-filter: blur(20px);
  border-top: 1px solid rgba($foreground, 0.1);
  left: 0;
  right: 0;
  padding: 12px 16px;
  padding-bottom: calc(12px + env(safe-area-inset-bottom));
  display: flex;
  align-items: center;
  gap: 16px;
  z-index: 100;
  // Glass effect included by class
  border-top: 1px solid rgba(0,0,0,0.05);

  .icon-actions {
    display: flex;
    gap: 16px;
    
    .action-btn {
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: 4px;
      
      .icon-circle {
        width: 44px;
        height: 44px;
        background: rgba($foreground, 0.1);
        border-radius: 50%;
        display: flex;
        align-items: center;
        justify-content: center;
        font-size: 20px;
        color: $foreground;
        transition: all 0.2s ease;
        
        &.favorited {
          background: rgba(255, 149, 0, 0.15);
        }
      }
      
      span { font-size: 10px; color: $text-secondary; }
    }
  }
  
  .grab-btn {
    flex: 1;
    height: 48px;
    border: none;
    background: $primary-color;
    color: #fff;
    font-size: 17px;
    font-weight: 600;
    border-radius: 24px; // Pill shape
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 4px 12px rgba(0, 122, 255, 0.3);
    transition: transform 0.2s;
    
    &:active { transform: scale(0.97); }
    &.btn-disabled { background: rgba($foreground, 0.4); box-shadow: none; }
    &.btn-grabbed { background: rgba($foreground, 0.4); }
  }
}

// 成功遮罩
.success-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(0,0,0,0.6);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 999;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
