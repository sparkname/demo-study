<template>
  <div class="order-card" @click="$emit('click')">
    <div class="card-header">
      <span :class="['status-tag', `status-${currentStatusCode}`]">
        {{ statusText }}
      </span>
      <span class="time">{{ formatTime(order.updateTime || order.createTime) }}</span>
    </div>
    
    <div class="card-body">
      <div class="task-info">
        <h3 class="title ellipsis">{{ order.title }}</h3>
        <div class="bounty">
          <span class="currency">¥</span>
          <span class="amount">{{ order.bounty }}</span>
        </div>
      </div>
      
      <!-- 新增：任务描述（截断显示） -->
      <p v-if="order.description" class="description ellipsis-2">
        {{ order.description }}
      </p>
      
      <!-- 新增：地点信息 -->
      <div v-if="locationText" class="location-info">
        <van-icon name="location-o" size="14" />
        <span>{{ locationText }}</span>
      </div>
      
      <!-- 新增：截止时间 -->
      <div v-if="order.expireTime || order.deadline" class="deadline-info">
        <van-icon name="clock-o" size="14" />
        <span>截止: {{ formatTime(order.expireTime || order.deadline) }}</span>
      </div>
      
      <!-- 新增：任务图片预览 -->
      <div v-if="orderImages.length" class="images-preview">
        <van-image
          v-for="(img, index) in orderImages.slice(0, 3)"
          :key="index"
          :src="img"
          fit="cover"
          radius="6"
          class="preview-img"
        />
        <span v-if="orderImages.length > 3" class="more-images">+{{ orderImages.length - 3 }}</span>
      </div>
      
      <div class="counterpart">
        <van-image 
          :src="order.counterpart?.avatar || DEFAULT_AVATAR" 
          round 
          width="32" 
          height="32"
          fit="cover"
        />
        <span class="name">
          {{ role === 'RECEIVED' ? '发布者' : '接单者' }}：
          {{ order.counterpart?.nickname || '等待接单' }}
        </span>
      </div>
    </div>
    
    <div v-if="showActions" class="card-actions">
      <!-- 删除按钮：仅对已完成/已取消状态显示 -->
      <van-button 
        v-if="canDelete"
        size="small" 
        plain
        icon="delete-o"
        @click.stop="$emit('delete')"
      >
        删除
      </van-button>
      <van-button 
        v-if="canCancel"
        size="small" 
        plain
        type="danger"
        @click.stop="$emit('cancel')"
      >
        取消任务
      </van-button>
      <van-button 
        v-if="canChat"
        size="small" 
        plain 
        @click.stop="$emit('chat')"
      >
        联系对方
      </van-button>
      <van-button 
        v-if="canComplete"
        type="primary" 
        size="small"
        @click.stop="$emit('complete')"
      >
        {{ completeButtonText }}
      </van-button>
      <van-button 
        v-if="canReview"
        type="warning" 
        size="small"
        @click.stop="$emit('review')"
      >
        评价
      </van-button>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { DEFAULT_AVATAR } from '@/utils/constants'

const props = defineProps({
  order: {
    type: Object,
    required: true
  },
  role: {
    type: String,
    default: 'RECEIVED'
  }
})

defineEmits(['click', 'complete', 'chat', 'cancel', 'review', 'delete'])

// 格式化时间
function formatTime(time) {
  if (!time) return ''
  // 处理后端返回的 LocalDateTime 格式
  if (Array.isArray(time)) {
    const [year, month, day, hour, minute] = time
    return `${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')} ${String(hour).padStart(2, '0')}:${String(minute).padStart(2, '0')}`
  }
  // 处理 ISO 字符串格式
  if (typeof time === 'string') {
    const date = new Date(time)
    if (!isNaN(date.getTime())) {
      return `${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
    }
  }
  return String(time)
}

// 解析地点信息
const locationText = computed(() => {
  const location = props.order.location
  if (!location) return ''
  
  if (typeof location === 'object') {
    const start = location.startPoint?.name || location.start || ''
    const end = location.endPoint?.name || location.end || ''
    if (start && end) return `${start} → ${end}`
    return start || end
  }
  
  // 字符串格式
  if (typeof location === 'string') {
    return location
  }
  
  return ''
})

// 解析任务图片
const orderImages = computed(() => {
  const order = props.order
  if (!order) return []
  
  // 优先使用 images 数组
  if (order.images && Array.isArray(order.images) && order.images.length) {
    return order.images
  }
  
  // 兼容 imageUrl 字符串（逗号分隔）
  if (order.imageUrl && typeof order.imageUrl === 'string') {
    return order.imageUrl.split(',').filter(url => url.trim())
  }
  
  return []
})

const statusText = computed(() => {
  const statusMap = {
    IN_PROGRESS: '进行中',
    COMPLETED: '已完成',
    CANCELLED: '已取消',
    WAITING: '待抢单',
    OPEN: '待抢单',
    PENDING_REVIEW: '待验收',
    GRABBED: '已接单'
  }
  // 兼容 statusCode（字符串）和 status（数字）两种格式
  const code = props.order.statusCode || props.order.status
  if (typeof code === 'number') {
    const numMap = { 0: 'WAITING', 1: 'IN_PROGRESS', 2: 'PENDING_REVIEW', 3: 'COMPLETED', 4: 'CANCELLED' }
    return statusMap[numMap[code]] || ''
  }
  return statusMap[code] || ''
})

// 计算当前状态码（兼容数字和字符串）
const currentStatusCode = computed(() => {
  const code = props.order.statusCode || props.order.status
  if (typeof code === 'number') {
    const numMap = { 0: 'WAITING', 1: 'IN_PROGRESS', 2: 'PENDING_REVIEW', 3: 'COMPLETED', 4: 'CANCELLED' }
    return numMap[code]
  }
  // 将 OPEN 映射为 WAITING
  if (code === 'OPEN') return 'WAITING'
  // 将 GRABBED 映射为 IN_PROGRESS
  if (code === 'GRABBED') return 'IN_PROGRESS'
  return code
})

const showActions = computed(() => {
  // 所有状态都可能有操作按钮（包括删除）
  return true
})

// 是否可以联系对方（只有已接单后才能联系）
const canChat = computed(() => {
  // 只有在进行中、待验收、已完成状态下才能联系对方
  return currentStatusCode.value === 'IN_PROGRESS' 
    || currentStatusCode.value === 'PENDING_REVIEW'
    || currentStatusCode.value === 'COMPLETED'
})

// 只有发布者且状态为待抢单时可以取消
const canCancel = computed(() => {
  return props.role === 'PUBLISHED' && currentStatusCode.value === 'WAITING'
})

// 修复：确认送达/收货逻辑
// 接单者在 IN_PROGRESS 状态可以 "确认送达"
// 发布者在 PENDING_REVIEW 状态可以 "确认收货"
const canComplete = computed(() => {
  if (props.role === 'RECEIVED') {
    // 接单者：进行中状态可以确认送达
    return currentStatusCode.value === 'IN_PROGRESS'
  } else {
    // 发布者：待验收状态可以确认收货
    return currentStatusCode.value === 'PENDING_REVIEW'
  }
})

// 只有已完成/已取消的订单可以删除
const canDelete = computed(() => {
  return currentStatusCode.value === 'COMPLETED' || currentStatusCode.value === 'CANCELLED'
})

// 只有已完成的订单且未评价时可以评价
const canReview = computed(() => {
  return currentStatusCode.value === 'COMPLETED' && !props.order.reviewed
})

const completeButtonText = computed(() => {
  if (props.role === 'RECEIVED') {
    return '确认送达'
  } else {
    // 发布者在待验收状态显示"确认收货"
    return currentStatusCode.value === 'PENDING_REVIEW' ? '确认收货' : '确认完成'
  }
})
</script>

<style lang="scss" scoped>
.order-card {
  margin: 12px 16px;
  padding: 16px;
  background: #fff;
  border-radius: $radius-lg;
  box-shadow: $shadow-sm;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
  
  .status-tag {
    padding: 4px 10px;
    font-size: 12px;
    border-radius: 10px;
    
    &.status-WAITING {
      color: #4CAF50;
      background: rgba(#4CAF50, 0.1);
    }
    
    &.status-IN_PROGRESS {
      color: $primary-color;
      background: rgba($primary-color, 0.1);
    }
    
    &.status-PENDING_REVIEW {
      color: #FF9800;
      background: rgba(#FF9800, 0.1);
    }
    
    &.status-COMPLETED {
      color: $success-dark;
      background: rgba($success-color, 0.1);
    }
    
    &.status-CANCELLED {
      color: $text-secondary;
      background: $bg-color;
    }
  }
  
  .time {
    font-size: 12px;
    color: $text-placeholder;
  }
}

.card-body {
  .task-info {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;
    
    .title {
      flex: 1;
      font-size: 16px;
      font-weight: 600;
      color: $text-primary;
      margin-right: 12px;
    }
    
    .bounty {
      display: flex;
      align-items: baseline;
      flex-shrink: 0;
      
      .currency {
        font-size: 12px;
        color: $bounty-color;
      }
      
      .amount {
        font-family: $font-family-number;
        font-size: 20px;
        font-weight: 700;
        color: $bounty-color;
      }
    }
  }
  
  .description {
    font-size: 13px;
    color: $text-secondary;
    line-height: 1.5;
    margin-bottom: 8px;
    
    &.ellipsis-2 {
      display: -webkit-box;
      -webkit-line-clamp: 2;
      -webkit-box-orient: vertical;
      overflow: hidden;
    }
  }
  
  .location-info,
  .deadline-info {
    display: flex;
    align-items: center;
    gap: 4px;
    font-size: 12px;
    color: $text-secondary;
    margin-bottom: 6px;
  }
  
  .images-preview {
    display: flex;
    gap: 6px;
    margin: 8px 0;
    align-items: center;
    
    .preview-img {
      width: 50px;
      height: 50px;
      border-radius: 6px;
      flex-shrink: 0;
    }
    
    .more-images {
      font-size: 12px;
      color: $text-secondary;
      padding: 4px 8px;
      background: $bg-color;
      border-radius: 4px;
    }
  }
  
  .counterpart {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-top: 8px;
    
    .name {
      font-size: 13px;
      color: $text-secondary;
    }
  }
}

.card-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid $border-color;
}
</style>
