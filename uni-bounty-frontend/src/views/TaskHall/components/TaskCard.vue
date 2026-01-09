<template>
  <div 
    class="task-card animate-enter" 
    :style="{ animationDelay: `${index * 0.05}s` }"
    @click="$emit('click')"
  >
    <!-- 顶部：发布者信息 + 分类标签 -->
    <div class="card-header">
      <div class="publisher-info">
        <van-image 
          :src="publisherAvatar"
          round 
          width="24" 
          height="24"
          fit="cover"
        />
        <span class="publisher-name">{{ publisherName }}</span>
      </div>
      <span class="category-tag">{{ categoryName }}</span>
    </div>
    
    <!-- 主内容区 -->
    <div class="card-main">
      <!-- 左侧图标 -->
      <div class="card-icon">
        <span>{{ categoryIcon }}</span>
      </div>
      
      <!-- 中间内容 -->
      <div class="card-content">
        <h3 class="title ellipsis">{{ task.title }}</h3>
        <div class="meta">
          <span class="time">{{ task.publishTimeText || formatTime(task.createTime) }}</span>
          <span v-if="task.distanceText" class="divider">·</span>
          <span v-if="task.distanceText" class="distance">{{ task.distanceText }}</span>
        </div>
        <div class="tags" v-if="displayTags.length">
          <span 
            v-for="tag in displayTags" 
            :key="tag" 
            class="tag"
            :class="{ 'tag-urgent': tag.includes('急') }"
          >
            {{ tag }}
          </span>
        </div>
      </div>
      
      <!-- 右侧赏金 -->
      <div class="card-bounty">
        <span class="currency">¥</span>
        <span class="amount">{{ formatBounty(task.bounty) }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { DEFAULT_AVATAR } from '@/utils/constants'
import { useUserStore } from '@/stores/user'

const props = defineProps({
  task: {
    type: Object,
    required: true
  },
  index: {
    type: Number,
    default: 0
  }
})

defineEmits(['click'])

const userStore = useUserStore()

// 分类图标映射
const categoryIcons = {
  EXPRESS: '📦',
  FOOD: '☕️',
  ERRAND: '🏃',
  PRINT: '🖨️',
  OTHER: '📋',
  0: '📦',
  1: '☕️',
  2: '🏃',
  3: '🖨️',
  4: '📋'
}

// 分类名称映射
const categoryNames = {
  EXPRESS: '快递代取',
  FOOD: '食品代购',
  ERRAND: '跑腿帮忙',
  PRINT: '打印服务',
  OTHER: '其他',
  0: '快递代取',
  1: '食品代购',
  2: '跑腿帮忙',
  3: '打印服务',
  4: '其他'
}

const categoryIcon = computed(() => {
  return categoryIcons[props.task.category] || '📋'
})

const categoryName = computed(() => {
  return categoryNames[props.task.category] || '其他'
})

// 获取任务发布者 ID
const publisherId = computed(() => {
  return props.task.publisherId || props.task.publisher?.id || props.task.publisher?.userId
})

// 判断是否是当前用户发布的任务
const isCurrentUserTask = computed(() => {
  const currentUserId = userStore.userInfo?.userId || userStore.userInfo?.id
  return currentUserId && publisherId.value && String(currentUserId) === String(publisherId.value)
})

// 发布者头像 - 如果是当前用户的任务，使用最新的头像
const publisherAvatar = computed(() => {
  if (isCurrentUserTask.value && userStore.userInfo?.avatar) {
    return userStore.userInfo.avatar
  }
  return props.task.publisher?.avatar 
    || props.task.publisherAvatar 
    || DEFAULT_AVATAR
})

// 发布者昵称 - 如果是当前用户的任务，使用最新的昵称
const publisherName = computed(() => {
  if (isCurrentUserTask.value && userStore.userInfo?.nickname) {
    return userStore.userInfo.nickname
  }
  return props.task.publisher?.nickname 
    || props.task.publisherNickname 
    || '匿名用户'
})

// 标签处理
const displayTags = computed(() => {
  // 如果有 tags 数组直接使用
  if (props.task.tags?.length) {
    return props.task.tags.slice(0, 2)
  }
  // 如果有 tag 字符串，按逗号分割
  if (props.task.tag) {
    return props.task.tag.split(',').slice(0, 2)
  }
  return []
})

// 格式化赏金
function formatBounty(amount) {
  return Number(amount).toFixed(1)
}

// 格式化时间
function formatTime(time) {
  if (!time) return ''
  // 处理后端返回的 LocalDateTime 格式
  if (Array.isArray(time)) {
    const [year, month, day, hour, minute] = time
    const date = new Date(year, month - 1, day, hour, minute)
    return getRelativeTime(date)
  }
  // 处理 ISO 字符串格式
  if (typeof time === 'string') {
    const date = new Date(time)
    if (!isNaN(date.getTime())) {
      return getRelativeTime(date)
    }
  }
  return String(time)
}

// 相对时间
function getRelativeTime(date) {
  const now = new Date()
  const diff = now - date
  const minutes = Math.floor(diff / 60000)
  const hours = Math.floor(diff / 3600000)
  const days = Math.floor(diff / 86400000)
  
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days < 7) return `${days}天前`
  return `${date.getMonth() + 1}/${date.getDate()}`
}
</script>

<style lang="scss" scoped>
.task-card {
  padding: 16px;
  margin: 12px 16px;
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(10px);
  border-radius: 20px;
  box-shadow: $shadow-sm;
  transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
  border: 1px solid rgba(255, 255, 255, 0.6);
  position: relative;
  overflow: hidden;
  
  // 悬停/激活效果
  &:hover {
    transform: translateY(-4px);
    box-shadow: $shadow-md;
    background: rgba(255, 255, 255, 0.95);
  }

  &:active {
    transform: scale(0.98);
    box-shadow: $shadow-sm;
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 14px;
  
  .publisher-info {
    display: flex;
    align-items: center;
    gap: 10px;
    
    .publisher-name {
      font-size: 14px;
      color: $text-secondary;
      font-weight: 600;
    }
  }
  
  .category-tag {
    padding: 6px 12px;
    font-size: 11px;
    color: #fff;
    background: $primary-gradient;
    border-radius: 999px;
    box-shadow: $shadow-colored-primary;
    font-weight: 600;
    letter-spacing: 0.5px;
  }
}

.card-main {
  display: flex;
  align-items: flex-start;
}

.card-icon {
  width: 52px;
  height: 52px;
  background: #F2F2F7;
  border-radius: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  flex-shrink: 0;
  color: $text-primary;
  box-shadow: inset 0 0 0 1px rgba(0,0,0,0.03);
}

.card-content {
  flex: 1;
  min-width: 0;
  margin: 0 16px;
  
  .title {
    font-size: 17px;
    font-weight: 700;
    color: $text-primary;
    margin-bottom: 8px;
    line-height: 1.4;
    letter-spacing: -0.3px;
  }
  
  .meta {
    font-size: 13px;
    color: $text-tertiary;
    margin-bottom: 10px;
    display: flex;
    align-items: center;
    
    .divider {
      margin: 0 6px;
      opacity: 0.5;
    }
  }
  
  .tags {
    display: flex;
    gap: 8px;
    
    .tag {
      padding: 4px 12px;
      font-size: 11px;
      color: $text-secondary;
      background: #F2F2F7;
      border-radius: 8px;
      font-weight: 600;
      
      &.tag-urgent {
        color: #fff;
        background: $danger-gradient;
        box-shadow: $shadow-colored-warning;
      }
    }
  }
}

.card-bounty {
  display: flex;
  align-items: baseline;
  flex-shrink: 0;
  background: $bounty-bg;
  padding: 6px 10px;
  border-radius: 12px;
  
  .currency {
    font-size: 14px;
    color: $bounty-color;
    font-weight: 700;
    margin-right: 2px;
  }
  
  .amount {
    font-family: $font-family-number;
    font-size: 24px;
    font-weight: 700;
    color: $bounty-color;
    letter-spacing: -0.5px;
  }
}
</style>
