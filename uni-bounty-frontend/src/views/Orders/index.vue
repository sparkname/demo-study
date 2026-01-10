<template>
  <div class="orders-page">
    <!-- Floating Decorations -->
    <FloatingDecorations :count="6" :seed="321" />
    
    <!-- Header -->
    <header class="orders-header">
      <div class="header-pattern"></div>
      <h1 class="heading-lg">
        <span class="text-gradient">我的订单</span>
        <span class="title-emoji animate-wiggle">📋</span>
      </h1>
    </header>

    <!-- Tab Switch -->
    <div class="tabs-container">
      <button
        v-for="(tab, index) in tabOptions"
        :key="tab.value"
        :class="['tab-btn', { 'tab-btn--active': activeTab === tab.value }]"
        :style="{ '--tab-color': tabColors[index] }"
        @click="onTabChange(tab.value)"
      >
        <span class="tab-icon">{{ tab.icon }}</span>
        <span class="tab-label">{{ tab.label }}</span>
      </button>
    </div>

    <!-- Status Filter -->
    <div class="status-filter">
      <button
        v-for="(status, index) in statusOptions"
        :key="status.value"
        :class="['filter-btn', { 'filter-btn--active': currentStatus === status.value }]"
        :style="{ '--filter-color': filterColors[index % filterColors.length] }"
        @click="currentStatus = status.value"
      >
        {{ status.label }}
      </button>
    </div>

    <!-- Order List -->
    <div class="order-list" ref="listRef" @scroll="handleScroll">
      <!-- Loading State -->
      <div v-if="firstLoading" class="loading-state">
        <span class="loading-emoji animate-bounce">✨</span>
        <span class="loading-emoji animate-bounce animate-delay-1">💫</span>
        <span class="loading-emoji animate-bounce animate-delay-2">⚡</span>
        <span class="loading-text">加载中...</span>
      </div>

      <!-- Empty State -->
      <div v-else-if="!loading && orderList.length === 0" class="empty-state">
        <span class="empty-icon animate-float">📭</span>
        <h3 class="empty-title">{{ emptyTitle }}</h3>
        <p class="empty-text">{{ emptyText }}</p>
        <MaxButton v-if="activeTab === 'RECEIVED'" @click="goToHall">
          去接单
        </MaxButton>
      </div>

      <!-- Order Cards -->
      <template v-else>
        <div
          v-for="(order, index) in orderList"
          :key="order.orderId || order.id"
          :class="['order-card', `order-card--${cardColors[index % cardColors.length]}`]"
          :style="{ transform: `rotate(${(index % 3 - 1) * 0.5}deg)` }"
          @click="goToDetail(order.orderId || order.id)"
        >
          <div class="card-pattern"></div>
          
          <!-- Card Header -->
          <div class="card-header">
            <div class="order-info">
              <MaxBadge :color="getStatusColor(order.status)" size="sm">
                {{ getStatusLabel(order.status) }}
              </MaxBadge>
              <span class="order-time">{{ formatTime(order.createTime) }}</span>
            </div>
            <div class="order-bounty">
              <span class="bounty-label">赏金</span>
              <span class="bounty-value">¥{{ order.bounty || order.reward || 0 }}</span>
            </div>
          </div>
          
          <!-- Card Content -->
          <div class="card-content">
            <h3 class="card-title ellipsis-2">{{ order.title || order.taskTitle || '任务' }}</h3>
            <p v-if="order.description" class="card-desc ellipsis-2">
              {{ order.description }}
            </p>
          </div>
          
          <!-- Card Footer -->
          <div class="card-footer">
            <div class="order-meta">
              <span v-if="order.category" class="meta-item">
                {{ getCategoryLabel(order.category) }}
              </span>
            </div>
            <div class="order-actions" @click.stop>
              <button 
                v-if="canComplete(order)" 
                class="action-btn action-btn--primary"
                @click="handleComplete(order)"
              >
                {{ activeTab === 'RECEIVED' ? '确认送达' : '确认收货' }}
              </button>
              <button 
                v-if="canCancel(order)" 
                class="action-btn action-btn--danger"
                @click="handleCancel(order)"
              >
                取消
              </button>
              <button 
                v-if="canReview(order)" 
                class="action-btn action-btn--secondary"
                @click="handleReview(order)"
              >
                评价
              </button>
              <button 
                v-if="canDelete(order)" 
                class="action-btn action-btn--ghost"
                @click="handleDelete(order)"
              >
                删除
              </button>
            </div>
          </div>
          
          <!-- Decorations -->
          <span class="card-deco card-deco--1">✨</span>
        </div>

        <!-- Loading More -->
        <div v-if="loading" class="loading-more">
          <span class="loading-emoji">✨</span>
          <span class="loading-text">加载更多...</span>
        </div>

        <!-- Finished -->
        <div v-else-if="finished" class="load-finished">
          <span>🎉</span>
          <span>没有更多订单了</span>
          <span>🎉</span>
        </div>
      </template>
    </div>

    <!-- Review Popup -->
    <MaxPopup v-model="showReviewDialog" title="评价订单" color="cyan">
      <div class="review-content">
        <div class="rate-section">
          <span class="rate-label">服务评分</span>
          <div class="star-rating">
            <button
              v-for="i in 5"
              :key="i"
              :class="['star-btn', { 'star-btn--active': reviewForm.score >= i }]"
              @click="reviewForm.score = i"
            >
              ⭐
            </button>
          </div>
        </div>
        <MaxInput
          v-model="reviewForm.content"
          type="textarea"
          label="评价内容"
          placeholder="请输入您的评价..."
          color="cyan"
          :maxlength="200"
          show-count
        />
      </div>
      <template #footer>
        <MaxButton variant="secondary" color="pink" @click="showReviewDialog = false">
          取消
        </MaxButton>
        <MaxButton @click="submitReview">
          提交评价
        </MaxButton>
      </template>
    </MaxPopup>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { orderApi } from '@/api/order'
import { taskApi } from '@/api/task'
import { MaxButton, MaxBadge, MaxInput, MaxPopup, FloatingDecorations, showMaxToast, showMaxConfirm } from '@/components/ui'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const router = useRouter()
const route = useRoute()

// Constants
const tabColors = ['#FF3AF2', '#00F5D4']
const cardColors = ['pink', 'cyan', 'yellow', 'orange', 'purple']
const filterColors = ['#FF3AF2', '#00F5D4', '#FFE600', '#FF6B35']

const tabOptions = [
  { value: 'RECEIVED', label: '我接的单', icon: '📥' },
  { value: 'PUBLISHED', label: '我发布的', icon: '📤' }
]

const statusOptions = [
  { value: 'ALL', label: '全部' },
  { value: 'IN_PROGRESS', label: '进行中' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'CANCELLED', label: '已取消' }
]

// State
const activeTab = ref('RECEIVED')
const currentStatus = ref('ALL')
const orderList = ref([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
const page = ref(1)
const firstLoading = ref(true)
const listRef = ref(null)

// Review
const showReviewDialog = ref(false)
const currentReviewOrder = ref(null)
const reviewForm = ref({ score: 5, content: '' })

// Computed
const emptyTitle = computed(() => {
  return activeTab.value === 'RECEIVED' ? '还没有接过任务' : '还没有发布任务'
})

const emptyText = computed(() => {
  return activeTab.value === 'RECEIVED' 
    ? '快去任务大厅看看吧' 
    : '点击底部"+"发布第一个任务'
})

// Status helpers
const statusMap = {
  0: { label: '待抢单', color: 'yellow' },
  1: { label: '进行中', color: 'cyan' },
  2: { label: '待确认', color: 'orange' },
  3: { label: '已完成', color: 'purple' },
  4: { label: '已取消', color: 'pink' },
  'OPEN': { label: '待抢单', color: 'yellow' },
  'IN_PROGRESS': { label: '进行中', color: 'cyan' },
  'PENDING_REVIEW': { label: '待确认', color: 'orange' },
  'COMPLETED': { label: '已完成', color: 'purple' },
  'CANCELLED': { label: '已取消', color: 'pink' }
}

function getStatusLabel(status) {
  return statusMap[status]?.label || '未知'
}

function getStatusColor(status) {
  return statusMap[status]?.color || 'purple'
}

const categoryMap = {
  EXPRESS: '快递代取',
  FOOD: '外卖代买',
  STUDY: '学习互助',
  ERRANDS: '跑腿代办',
  OTHER: '其他'
}

function getCategoryLabel(category) {
  return categoryMap[category] || '其他'
}

function formatTime(time) {
  if (!time) return ''
  return dayjs(time).fromNow()
}

// Action helpers
function canComplete(order) {
  const status = order.status || order.statusCode
  return status === 1 || status === 'IN_PROGRESS' || status === 2 || status === 'PENDING_REVIEW'
}

function canCancel(order) {
  const status = order.status || order.statusCode
  return (status === 0 || status === 'OPEN' || status === 1 || status === 'IN_PROGRESS') 
    && activeTab.value === 'PUBLISHED'
}

function canReview(order) {
  const status = order.status || order.statusCode
  return (status === 3 || status === 'COMPLETED') && !order.reviewed
}

function canDelete(order) {
  const status = order.status || order.statusCode
  return status === 3 || status === 'COMPLETED' || status === 4 || status === 'CANCELLED'
}

// Load orders
async function loadMore() {
  if (loading.value || finished.value) return
  
  loading.value = true
  
  try {
    const params = {
      type: activeTab.value,
      page: page.value,
      pageSize: 20
    }
    
    if (currentStatus.value !== 'ALL') {
      params.status = currentStatus.value
    }
    
    const res = await orderApi.getMyOrders(params)
    
    if (res.code === 200) {
      const list = res.data?.list || []
      const total = res.data?.total || 0
      
      if (page.value === 1) {
        orderList.value = list
      } else {
        orderList.value.push(...list)
      }
      
      page.value++
      
      if (list.length === 0 || orderList.value.length >= total) {
        finished.value = true
      }
    } else {
      finished.value = true
      showMaxToast({ message: res.message || '加载失败', type: 'error' })
    }
  } catch (error) {
    finished.value = true
    showMaxToast({ message: '网络错误，请重试', type: 'error' })
  } finally {
    loading.value = false
    firstLoading.value = false
  }
}

// Tab change
function onTabChange(value) {
  if (activeTab.value === value) return
  activeTab.value = value
  orderList.value = []
  page.value = 1
  finished.value = false
  firstLoading.value = true
  loadMore()
}

// Status filter
watch(currentStatus, () => {
  orderList.value = []
  page.value = 1
  finished.value = false
  firstLoading.value = true
  loadMore()
})

// Scroll handler
function handleScroll(e) {
  if (loading.value || finished.value) return
  
  const { scrollTop, scrollHeight, clientHeight } = e.target
  if (scrollHeight - scrollTop - clientHeight < 100) {
    loadMore()
  }
}

// Actions
async function handleComplete(order) {
  const buttonText = activeTab.value === 'RECEIVED' ? '确认送达' : '确认收货'
  const message = activeTab.value === 'RECEIVED' 
    ? '确认已将物品送达发布者？' 
    : '确认已收到接单者的服务？赏金将支付给接单者。'
  
  const confirmed = await showMaxConfirm({ title: buttonText, message })
  if (!confirmed) return
  
  const taskId = order.orderId || order.taskId || order.id
  
  try {
    let res
    if (activeTab.value === 'RECEIVED') {
      res = await taskApi.submit(taskId, {})
    } else {
      res = await taskApi.confirm(taskId)
    }
    
    if (res.code === 200 || res.success === true) {
      showMaxToast({ 
        message: activeTab.value === 'RECEIVED' ? '已提交，等待发布者确认' : '任务已完成，赏金已支付', 
        type: 'success' 
      })
      
      const targetOrder = orderList.value.find(o => (o.orderId || o.taskId || o.id) === taskId)
      if (targetOrder) {
        targetOrder.status = activeTab.value === 'RECEIVED' ? 2 : 3
        targetOrder.statusCode = activeTab.value === 'RECEIVED' ? 'PENDING_REVIEW' : 'COMPLETED'
      }
    } else {
      showMaxToast({ message: res.message || '操作失败', type: 'error' })
    }
  } catch (error) {
    showMaxToast({ message: '操作失败，请重试', type: 'error' })
  }
}

async function handleCancel(order) {
  const confirmed = await showMaxConfirm({
    title: '确认取消',
    message: '确定要取消该任务吗？取消后赏金将退回账户。'
  })
  if (!confirmed) return
  
  const taskId = order.orderId || order.taskId || order.id
  
  try {
    const res = await taskApi.cancel(taskId)
    
    if (res.code === 200 || res.success === true) {
      showMaxToast({ message: '任务已取消，赏金将退回账户', type: 'success' })
      
      const targetOrder = orderList.value.find(o => (o.orderId || o.taskId || o.id) === taskId)
      if (targetOrder) {
        targetOrder.status = 4
        targetOrder.statusCode = 'CANCELLED'
      }
      
      if (currentStatus.value === 'IN_PROGRESS') {
        const index = orderList.value.findIndex(o => (o.orderId || o.taskId || o.id) === taskId)
        if (index > -1) {
          orderList.value.splice(index, 1)
        }
      }
    } else {
      showMaxToast({ message: res.message || '取消失败', type: 'error' })
    }
  } catch (error) {
    showMaxToast({ message: '取消失败，请重试', type: 'error' })
  }
}

function handleReview(order) {
  currentReviewOrder.value = order
  reviewForm.value = { score: 5, content: '' }
  showReviewDialog.value = true
}

async function submitReview() {
  if (!reviewForm.value.score) {
    showMaxToast({ message: '请选择评分', type: 'warning' })
    return
  }
  
  const taskId = currentReviewOrder.value?.orderId || currentReviewOrder.value?.id
  
  try {
    const res = await taskApi.addReview(taskId, {
      score: reviewForm.value.score,
      content: reviewForm.value.content || ''
    })
    
    if (res.code === 200) {
      showMaxToast({ message: '评价成功', type: 'success' })
      showReviewDialog.value = false
      
      const order = orderList.value.find(o => (o.orderId || o.id) === taskId)
      if (order) {
        order.reviewed = true
      }
    } else {
      showMaxToast({ message: res.message || '评价失败', type: 'error' })
    }
  } catch (error) {
    showMaxToast({ message: '评价失败，请重试', type: 'error' })
  }
}

async function handleDelete(order) {
  const confirmed = await showMaxConfirm({
    title: '确认删除',
    message: '确定要永久删除这条订单记录吗？此操作不可恢复。'
  })
  if (!confirmed) return
  
  const taskId = order.orderId || order.taskId || order.id
  
  try {
    const res = await taskApi.delete(taskId)
    
    if (res.code === 200) {
      const index = orderList.value.findIndex(o => (o.orderId || o.taskId || o.id) === taskId)
      if (index > -1) {
        orderList.value.splice(index, 1)
      }
      showMaxToast({ message: '订单已删除', type: 'success' })
    } else {
      showMaxToast({ message: res.msg || res.message || '删除失败', type: 'error' })
    }
  } catch (error) {
    showMaxToast({ message: '删除失败，请重试', type: 'error' })
  }
}

function goToDetail(orderId) {
  router.push(`/order/${orderId}`)
}

function goToHall() {
  router.push('/')
}

// Mounted
onMounted(() => {
  const queryType = route.query.type
  if (queryType === 'PUBLISHED' || queryType === 'RECEIVED') {
    activeTab.value = queryType
  }
  
  const queryStatus = route.query.status
  if (queryStatus && statusOptions.find(s => s.value === queryStatus)) {
    currentStatus.value = queryStatus
  }
  
  loadMore()
})

// Watch route
watch(() => route.query, (newQuery) => {
  if (newQuery.type && (newQuery.type === 'PUBLISHED' || newQuery.type === 'RECEIVED')) {
    if (activeTab.value !== newQuery.type) {
      onTabChange(newQuery.type)
    }
  }
}, { immediate: false })
</script>

<style lang="scss" scoped>
.orders-page {
  min-height: 100vh;
  padding-bottom: 90px;
  position: relative;
}

// Header
.orders-header {
  position: relative;
  padding: $space-6 $space-4;
  padding-top: calc($space-6 + env(safe-area-inset-top));
  overflow: hidden;

  .header-pattern {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    @include pattern-mesh;
    opacity: 0.15;
    pointer-events: none;
  }

  h1 {
    display: flex;
    align-items: center;
    gap: $space-3;
    margin: 0;
    position: relative;
    z-index: 1;
  }

  .title-emoji {
    font-size: $text-3xl;
  }
}

// Tabs
.tabs-container {
  display: flex;
  gap: $space-3;
  padding: $space-3 $space-4;
  background: rgba($void-light, 0.9);
  backdrop-filter: blur(20px);
  border-bottom: 3px solid rgba($foreground, 0.1);
}

.tab-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-2;
  padding: $space-3;
  background: transparent;
  border: 3px solid transparent;
  border-radius: $radius-xl;
  cursor: pointer;
  transition: all 0.3s ease;

  .tab-icon {
    font-size: $text-xl;
    transition: transform 0.3s ease;
  }

  .tab-label {
    font-family: $font-heading;
    font-size: $text-sm;
    font-weight: 700;
    text-transform: uppercase;
    color: rgba($foreground, 0.5);
  }

  &--active {
    border-color: var(--tab-color);
    background: rgba(var(--tab-color), 0.1);

    .tab-icon {
      transform: scale(1.2);
    }

    .tab-label {
      color: var(--tab-color);
    }
  }
}

// Status Filter
.status-filter {
  display: flex;
  gap: $space-2;
  padding: $space-3 $space-4;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;

  &::-webkit-scrollbar {
    display: none;
  }
}

.filter-btn {
  flex-shrink: 0;
  padding: $space-2 $space-4;
  background: rgba($void-light, 0.6);
  border: 2px solid transparent;
  border-radius: $radius-full;
  font-family: $font-heading;
  font-size: $text-xs;
  font-weight: 700;
  text-transform: uppercase;
  color: rgba($foreground, 0.6);
  cursor: pointer;
  transition: all 0.2s ease;

  &--active {
    border-color: var(--filter-color);
    background: rgba(var(--filter-color), 0.15);
    color: var(--filter-color);
  }

  &:hover:not(.filter-btn--active) {
    background: rgba($foreground, 0.1);
  }
}

// Order List
.order-list {
  padding: $space-5;
  padding-top: $space-8;
  display: flex;
  flex-direction: column;
  gap: $space-8;
  max-height: calc(100vh - 250px);
  overflow-y: auto;
  position: relative;
  z-index: 1;
}

// Loading
.loading-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: $space-16;
  gap: $space-3;

  .loading-emoji {
    font-size: $text-3xl;
  }

  .loading-text {
    font-family: $font-heading;
    font-weight: 700;
    color: rgba($foreground, 0.6);
    text-transform: uppercase;
  }
}

// Empty State
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: $space-16 $space-6;
  text-align: center;

  .empty-icon {
    font-size: 80px;
    margin-bottom: $space-6;
  }

  .empty-title {
    font-family: $font-heading;
    font-size: $text-2xl;
    font-weight: 800;
    color: $foreground;
    @include text-shadow('sm');
    margin: 0 0 $space-2;
  }

  .empty-text {
    color: rgba($foreground, 0.6);
    margin-bottom: $space-6;
  }
}

// Order Card
.order-card {
  position: relative;
  background: rgba($void-light, 0.9);
  backdrop-filter: blur(12px);
  border: $border-base solid;
  border-radius: $radius-2xl;
  padding: $space-6 $space-5;
  cursor: pointer;
  transition: all 0.3s ease;
  overflow: visible;
  z-index: 2;

  .card-pattern {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    @include pattern-dots($accent-2, 20px);
    opacity: 0.08;
    pointer-events: none;
    z-index: -1;
  }

  .card-deco {
    position: absolute;
    top: -8px;
    right: 12px;
    font-size: 16px;
    opacity: 0;
    transition: all 0.3s ease;
    pointer-events: none;
  }

  &:hover {
    transform: translateY(-4px) scale(1.01) !important;

    .card-deco {
      opacity: 1;
    }
  }

  // Color variants
  &--pink { border-color: $accent-1; box-shadow: 4px 4px 0 $accent-3, 8px 8px 0 $accent-5; }
  &--cyan { border-color: $accent-2; box-shadow: 4px 4px 0 $accent-4, 8px 8px 0 $accent-1; }
  &--yellow { border-color: $accent-3; box-shadow: 4px 4px 0 $accent-1, 8px 8px 0 $accent-5; }
  &--orange { border-color: $accent-4; box-shadow: 4px 4px 0 $accent-2, 8px 8px 0 $accent-5; }
  &--purple { border-color: $accent-5; box-shadow: 4px 4px 0 $accent-1, 8px 8px 0 $accent-2; }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: $space-4;
  position: relative;
  z-index: 1;
}

.order-info {
  display: flex;
  flex-direction: column;
  gap: $space-2;
}

.order-time {
  font-size: $text-sm;
  color: rgba($foreground, 0.6);
}

.order-bounty {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  padding: $space-3 $space-4;
  background: rgba($accent-3, 0.2);
  border: 3px solid $accent-3;
  border-radius: $radius-xl;
  min-width: 80px;

  .bounty-label {
    font-size: $text-xs;
    font-weight: 700;
    text-transform: uppercase;
    color: rgba($accent-3, 0.9);
  }

  .bounty-value {
    font-family: $font-heading;
    font-size: $text-2xl;
    font-weight: 800;
    color: $accent-3;
  }
}

.card-content {
  margin-bottom: $space-5;
  position: relative;
  z-index: 1;

  .card-title {
    font-family: $font-heading;
    font-size: $text-xl;
    font-weight: 800;
    color: $foreground;
    margin: 0 0 $space-3;
    text-transform: uppercase;
    @include text-shadow('sm');
    line-height: 1.3;
  }

  .card-desc {
    font-size: $text-base;
    color: rgba($foreground, 0.75);
    line-height: 1.6;
    margin: 0;
  }
}

.card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  position: relative;
  z-index: 1;
}

.order-meta {
  .meta-item {
    font-size: $text-sm;
    color: rgba($foreground, 0.6);
  }
}

.order-actions {
  display: flex;
  gap: $space-2;
}

.action-btn {
  padding: $space-2 $space-3;
  font-family: $font-heading;
  font-size: $text-xs;
  font-weight: 700;
  text-transform: uppercase;
  border-radius: $radius-lg;
  cursor: pointer;
  transition: all 0.2s ease;

  &--primary {
    background: $accent-2;
    border: 2px solid $accent-2;
    color: $void;

    &:hover {
      transform: scale(1.05);
    }
  }

  &--secondary {
    background: transparent;
    border: 2px solid $accent-5;
    color: $accent-5;

    &:hover {
      background: $accent-5;
      color: $foreground;
    }
  }

  &--danger {
    background: transparent;
    border: 2px solid $accent-1;
    color: $accent-1;

    &:hover {
      background: $accent-1;
      color: $foreground;
    }
  }

  &--ghost {
    background: transparent;
    border: 2px dashed rgba($foreground, 0.3);
    color: rgba($foreground, 0.5);

    &:hover {
      border-color: $accent-1;
      color: $accent-1;
    }
  }
}

// Loading More
.loading-more {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-2;
  padding: $space-6;

  .loading-emoji {
    font-size: $text-xl;
    animation: bounce 0.8s ease-in-out infinite;
  }

  .loading-text {
    font-family: $font-heading;
    font-weight: 700;
    color: rgba($foreground, 0.6);
  }
}

.load-finished {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-3;
  padding: $space-6;
  font-family: $font-heading;
  font-size: $text-sm;
  font-weight: 700;
  text-transform: uppercase;
  color: rgba($foreground, 0.4);
}

// Review
.review-content {
  padding: $space-4 0;
}

.rate-section {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: $space-4;
}

.rate-label {
  font-family: $font-heading;
  font-size: $text-sm;
  font-weight: 700;
  text-transform: uppercase;
  color: $accent-2;
}

.star-rating {
  display: flex;
  gap: $space-1;
}

.star-btn {
  background: transparent;
  border: none;
  font-size: $text-2xl;
  cursor: pointer;
  transition: all 0.2s ease;
  opacity: 0.3;
  filter: grayscale(1);

  &--active {
    opacity: 1;
    filter: none;
    transform: scale(1.1);
  }

  &:hover {
    transform: scale(1.2);
  }
}

// Animations
.animate-bounce {
  animation: bounce 0.8s ease-in-out infinite;
}

@keyframes bounce {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
}
</style>
