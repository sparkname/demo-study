<template>
  <div class="order-detail-page">
    <van-nav-bar
      title="订单详情"
      left-arrow
      @click-left="goBack"
    />
    
    <!-- 加载中 -->
    <template v-if="loading">
      <van-loading class="page-loading" size="32" />
    </template>
    
    <template v-else-if="order">
      <!-- 订单状态 -->
      <div :class="['status-header', `status-${order.status}`]">
        <div class="status-icon">{{ statusIcon }}</div>
        <h2 class="status-text">{{ statusText }}</h2>
        <p v-if="order.status === 'IN_PROGRESS'" class="status-hint">
          请尽快完成任务，对方正在等待
        </p>
      </div>
      
      <!-- 任务信息 -->
      <div class="info-card">
        <div class="card-header-row">
          <h3 class="card-title">任务信息</h3>
          <span class="view-detail-btn" @click="goToTaskDetail">
            查看原帖 <van-icon name="arrow" />
          </span>
        </div>
        
        <div class="task-info">
          <h4>{{ order.title }}</h4>
          <p>{{ order.description }}</p>
          
          <!-- 任务图片展示 -->
          <div v-if="taskImages.length" class="task-images">
            <van-image
              v-for="(img, index) in taskImages"
              :key="index"
              :src="img"
              width="60"
              height="60"
              radius="8"
              fit="cover"
              @click.stop="previewImage(index)"
            />
          </div>
        </div>
        
        <div class="bounty-row">
          <span class="label">赏金</span>
          <span class="bounty">¥{{ order.bounty }}</span>
        </div>
      </div>
      
      <!-- 对方信息 -->
      <div class="info-card">
        <h3 class="card-title">{{ isPublisher ? '接单者信息' : '发布者信息' }}</h3>
        <div class="user-info">
          <van-image 
            :src="counterpart?.avatar" 
            round 
            width="48" 
            height="48"
          />
          <div class="info">
            <div class="name">{{ counterpart?.nickname }}</div>
            <div v-if="order.status === 'IN_PROGRESS'" class="phone">
              联系电话：{{ counterpart?.phone }}
            </div>
          </div>
          <van-button 
            v-if="order.status === 'IN_PROGRESS'"
            type="primary" 
            size="small" 
            round
            icon="phone-o"
            @click="callPhone"
          >
            联系
          </van-button>
        </div>
      </div>
      
      <!-- 订单时间线 -->
      <div class="info-card">
        <h3 class="card-title">订单进度</h3>
        <van-steps 
          :active="currentStep" 
          direction="vertical"
          active-color="#FF5722"
        >
          <van-step v-for="item in order.timeline" :key="item.type">
            <template #active-icon>
              <span class="step-icon active">✓</span>
            </template>
            <template #inactive-icon>
              <span class="step-icon">○</span>
            </template>
            <h4>{{ item.title }}</h4>
            <p>{{ formatTime(item.time) }}</p>
          </van-step>
        </van-steps>
      </div>
      
      <!-- 底部操作 -->
      <div v-if="showActions" class="action-bar safe-area-bottom">
        <van-button 
          plain 
          type="default"
          @click="handleChat"
        >
          联系对方
        </van-button>
        <van-button 
          type="primary"
          @click="handleComplete"
        >
          {{ completeButtonText }}
        </van-button>
      </div>
    </template>
    
    <!-- 完成确认弹窗 -->
    <van-dialog
      v-model:show="showCompleteDialog"
      :title="completeDialogTitle"
      show-cancel-button
      confirm-button-text="确认"
      confirm-button-color="#FF5722"
      @confirm="confirmComplete"
    >
      <div class="complete-dialog-content">
        <p>{{ completeDialogMessage }}</p>
        <van-uploader
          v-if="!isPublisher"
          v-model="proofImages"
          :max-count="1"
          upload-text="上传凭证"
        />
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Toast, showImagePreview } from 'vant'
import { orderApi } from '@/api/order'
import { taskApi } from '@/api/task'
import { useUserStore } from '@/stores/user'
import dayjs from 'dayjs'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 状态
const loading = ref(true)
const order = ref(null)
const showCompleteDialog = ref(false)
const proofImages = ref([])

// 任务图片处理
const taskImages = computed(() => {
  if (!order.value) return []
  if (Array.isArray(order.value.images) && order.value.images.length > 0) return order.value.images
  if (order.value.imageUrl) return order.value.imageUrl.split(',').filter(i => i)
  return []
})

// 查看任务详情
function goToTaskDetail() {
  const taskId = order.value.taskId || order.value.id
  router.push(`/task/${taskId}`)
}

// 预览图片
function previewImage(index) {
  showImagePreview({
    images: taskImages.value,
    startPosition: index
  })
}

// 计算属性
const isPublisher = computed(() => {
  const currentUserId = userStore.userInfo?.userId || userStore.userInfo?.id || userStore.userId
  const publisherId = order.value?.publisher?.userId || order.value?.publisher?.id || order.value?.publisherId
  return currentUserId && publisherId && String(currentUserId) === String(publisherId)
})

const counterpart = computed(() => {
  return isPublisher.value ? order.value?.receiver : order.value?.publisher
})

const statusIcon = computed(() => {
  const icons = {
    IN_PROGRESS: '🚀',
    COMPLETED: '✅',
    CANCELLED: '❌'
  }
  return icons[order.value?.status] || '📋'
})

const statusText = computed(() => {
  const texts = {
    IN_PROGRESS: '进行中',
    COMPLETED: '已完成',
    CANCELLED: '已取消'
  }
  return texts[order.value?.status] || ''
})

const currentStep = computed(() => {
  return (order.value?.timeline?.length || 1) - 1
})

const showActions = computed(() => {
  return order.value?.status === 'IN_PROGRESS'
})

const completeButtonText = computed(() => {
  return isPublisher.value ? '确认收货' : '确认送达'
})

const completeDialogTitle = computed(() => {
  return isPublisher.value ? '确认收货' : '确认送达'
})

const completeDialogMessage = computed(() => {
  return isPublisher.value 
    ? '确认已收到物品/服务吗？确认后赏金将支付给接单者。'
    : '确认已送达吗？建议上传送达凭证。'
})

// 获取订单详情
async function fetchOrderDetail() {
  loading.value = true
  
  try {
    const res = await orderApi.getDetail(route.params.id)
    if (res.code === 200) {
      order.value = res.data
    } else {
      Toast.fail('订单不存在')
      router.back()
    }
  } catch (error) {
    Toast.fail('加载失败')
  } finally {
    loading.value = false
  }
}

// 联系对方
function handleChat() {
  const targetUserId = isPublisher.value 
    ? (order.value?.receiver?.id || order.value?.receiver?.userId || order.value?.receiverId)
    : (order.value?.publisher?.id || order.value?.publisher?.userId || order.value?.publisherId)
  
  const taskId = order.value?.orderId || order.value?.taskId || order.value?.id
  
  if (targetUserId) {
    router.push({
      path: '/chat',
      query: { userId: targetUserId, taskId }
    })
  } else {
    Toast('无法获取对方信息')
  }
}

// 打电话
function callPhone() {
  if (counterpart.value?.phone) {
    window.location.href = `tel:${counterpart.value.phone}`
  }
}

// 完成订单
function handleComplete() {
  showCompleteDialog.value = true
}

async function confirmComplete() {
  try {
    const orderId = order.value.orderId || order.value.taskId || order.value.id
    const data = {
      role: isPublisher.value ? 'PUBLISHER' : 'RECEIVER',
      images: proofImages.value.map(f => f.url).filter(Boolean)
    }
    
    let res
    if (isPublisher.value) {
      // 发布者确认收货，使用 taskApi.confirm
      res = await taskApi.confirm(orderId)
    } else {
      // 接单者确认送达，使用 taskApi.submit
      res = await taskApi.submit(orderId, data)
    }
    
    if (res.code === 200 || res.success === true) {
      const message = isPublisher.value ? '任务已完成，赏金已支付' : '已提交，等待发布者确认'
      Toast.success(message)
      
      // 更新余额（如果有返回）
      if (res.data?.balance !== undefined) {
        userStore.updateBalance(res.data.balance)
      }
      
      // 刷新订单详情
      fetchOrderDetail()
    } else {
      Toast.fail(res.message || '操作失败')
    }
  } catch (error) {
    Toast.fail('网络错误')
  }
}

// 格式化时间
function formatTime(time) {
  return dayjs(time).format('MM-DD HH:mm')
}

// 返回
function goBack() {
  router.back()
}

onMounted(() => {
  fetchOrderDetail()
})
</script>

<style lang="scss" scoped>
.order-detail-page {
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

.page-loading {
  display: flex;
  justify-content: center;
  padding: 100px 0;
}

.status-header {
  padding: 40px 20px;
  text-align: center;
  position: relative;
  overflow: hidden;
  margin-bottom: 20px;
  border-bottom-left-radius: 30px;
  border-bottom-right-radius: 30px;
  box-shadow: 0 10px 30px rgba(0,0,0,0.3);
  
  // Dynamic Pattern Overlay
  &::after {
    content: '';
    position: absolute;
    top: 0; left: 0; right: 0; bottom: 0;
    @include pattern-stripes(rgba(255,255,255,0.1), 45deg);
    opacity: 0.2;
  }
  
  &.status-IN_PROGRESS {
    background: linear-gradient(135deg, $accent-5, $accent-1);
  }
  
  &.status-COMPLETED {
    background: linear-gradient(135deg, $accent-2, darken($accent-2, 20%));
  }
  
  &.status-CANCELLED {
    background: linear-gradient(135deg, #666, #333);
  }
  
  .status-icon {
    font-size: 56px;
    margin-bottom: 12px;
    filter: drop-shadow(0 4px 8px rgba(0,0,0,0.2));
    animation: float 3s ease-in-out infinite;
  }
  
  .status-text {
    font-family: $font-heading;
    font-size: 28px;
    color: #fff;
    font-weight: 800;
    margin-bottom: 8px;
    text-shadow: 0 2px 4px rgba(0,0,0,0.2);
  }
  
  .status-hint {
    font-size: 14px;
    color: rgba(255,255,255,0.9);
    font-weight: 500;
  }
}

.info-card {
  margin: 16px;
  padding: 20px;
  background: rgba($void-light, 0.6);
  backdrop-filter: blur(20px);
  border: 1px solid rgba($foreground, 0.1);
  border-radius: 20px;
  box-shadow: 0 4px 20px rgba(0,0,0,0.2);
  transition: transform 0.2s;
  
  &:active {
    transform: scale(0.98);
  }
  
  .card-header-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 16px;
    padding-bottom: 12px;
    border-bottom: 1px solid rgba($foreground, 0.1);
    
    .card-title {
      font-size: 16px;
      font-weight: 700;
      color: $accent-3;
      text-transform: uppercase;
      letter-spacing: 0.5px;
      margin: 0;
    }
    
    .view-detail-btn {
      font-size: 13px;
      color: $accent-2;
      display: flex;
      align-items: center;
      gap: 4px;
      font-weight: 600;
    }
  }
  
  .task-info {
    margin-bottom: 20px;
    
    h4 {
      font-size: 18px;
      color: $foreground;
      margin-bottom: 8px;
      font-weight: 600;
      line-height: 1.4;
    }
    
    p {
      font-size: 15px;
      color: rgba($foreground, 0.7);
      line-height: 1.6;
    }
    
    .task-images {
      display: flex;
      gap: 12px;
      margin-top: 16px;
      overflow-x: auto;
      padding-bottom: 4px;
      
      &::-webkit-scrollbar { display: none; }
    }
  }
  
  .bounty-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-top: 16px;
    border-top: 1px dashed rgba($foreground, 0.2);
    
    .label {
      color: rgba($foreground, 0.6);
      font-size: 14px;
    }
    
    .bounty {
      font-family: $font-family-number;
      font-size: 24px;
      font-weight: 700;
      color: $accent-3;
      text-shadow: 0 0 10px rgba($accent-3, 0.4);
    }
  }
  
  .user-info {
    display: flex;
    align-items: center;
    
    .info {
      flex: 1;
      margin-left: 16px;
      
      .name {
        font-size: 17px;
        font-weight: 700;
        color: $foreground;
        margin-bottom: 6px;
      }
      
      .phone {
        font-size: 14px;
        color: $accent-2;
        font-family: $font-number;
      }
    }
  }
}

.step-icon {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  background: rgba($foreground, 0.1);
  color: rgba($foreground, 0.5);
  transition: all 0.3s;
  
  &.active {
    background: $accent-2;
    color: $void;
    box-shadow: 0 0 10px rgba($accent-2, 0.5);
    transform: scale(1.1);
  }
}

:deep(.van-step__title) {
  h4 {
    font-size: 15px;
    color: $foreground;
    margin-bottom: 6px;
    font-weight: 600;
  }
  
  p {
    font-size: 13px;
    color: rgba($foreground, 0.6);
  }
}

:deep(.van-step__line) {
  background-color: rgba($foreground, 0.1);
}

.action-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  gap: 16px;
  padding: 16px 20px;
  padding-bottom: calc(16px + env(safe-area-inset-bottom));
  background: rgba($void-light, 0.9);
  backdrop-filter: blur(20px);
  border-top: 1px solid rgba($foreground, 0.1);
  z-index: 100;
  
  .van-button {
    flex: 1;
    height: 48px;
    border-radius: 24px;
    font-weight: 700;
    font-size: 16px;
    border: none;
    
    &--plain {
      background: rgba($foreground, 0.1);
      color: $foreground;
      border: 1px solid rgba($foreground, 0.2);
    }
    
    &--primary {
      background: linear-gradient(135deg, $accent-1, $accent-5);
      color: #fff;
      box-shadow: 0 4px 12px rgba($accent-1, 0.4);
    }
  }
}

.complete-dialog-content {
  padding: 20px;
  text-align: center;
  
  p {
    font-size: 15px;
    color: #333; // Vant dialog background is white by default
    line-height: 1.6;
    margin-bottom: 20px;
  }
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}
</style>
