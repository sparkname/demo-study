<template>
  <div class="task-hall">
    <!-- Floating Decorations -->
    <FloatingDecorations :count="10" :seed="123" />
    
    <!-- Header -->
    <header class="hall-header">
      <div class="header-pattern"></div>
      
      <div class="header-main">
        <div class="header-title">
          <h1 class="heading-xl text-gradient">校园悬赏</h1>
          <span class="title-emoji animate-wiggle">🎯</span>
        </div>
        
        <!-- Campus Filter -->
        <button class="campus-btn" @click="showCampusPicker = true">
          <span>{{ currentCampus || '全部校区' }}</span>
          <span class="campus-arrow">▼</span>
        </button>
      </div>
      
      <!-- Search Bar -->
      <div class="search-bar" @click="goToSearch">
        <span class="search-icon">🔍</span>
        <span class="search-placeholder">搜索任务、快递、代买...</span>
        <button class="message-btn" @click.stop="goToMessages">
          <span>🔔</span>
          <span v-if="unreadCount" class="message-badge">
            {{ unreadCount > 99 ? '99+' : unreadCount }}
          </span>
        </button>
      </div>
    </header>

    <!-- Tabs -->
    <div class="tabs-container">
      <div class="tabs-scroll">
        <button
          v-for="(tab, index) in tabList"
          :key="tab.name"
          :class="['tab-btn', { 'tab-btn--active': activeTab === tab.name }]"
          :style="{ '--tab-color': tabColors[index % tabColors.length] }"
          @click="onTabChange(tab.name)"
        >
          <span class="tab-icon">{{ tab.icon }}</span>
          <span class="tab-label">{{ tab.title }}</span>
        </button>
      </div>
      <div class="tabs-indicator" :style="indicatorStyle"></div>
    </div>

    <!-- Task List -->
    <div class="task-list" ref="listRef" @scroll="handleScroll">
      <!-- Skeleton Loading -->
      <template v-if="firstLoading">
        <div v-for="i in 5" :key="i" class="task-skeleton">
          <div class="skeleton-header">
            <div class="skeleton-avatar"></div>
            <div class="skeleton-info">
              <div class="skeleton-line skeleton-line--short"></div>
              <div class="skeleton-line skeleton-line--long"></div>
            </div>
          </div>
          <div class="skeleton-content">
            <div class="skeleton-line"></div>
            <div class="skeleton-line skeleton-line--medium"></div>
          </div>
        </div>
      </template>

      <!-- Empty State -->
      <div v-else-if="taskList.length === 0" class="empty-state">
        <span class="empty-icon animate-float">🏖️</span>
        <h3 class="empty-title">暂无悬赏任务</h3>
        <p class="empty-text">去喝杯咖啡吧 ☕️</p>
        <MaxButton @click="onRefresh">刷新看看</MaxButton>
      </div>

      <!-- Task Cards -->
      <template v-else>
        <div
          v-for="(task, index) in taskList"
          :key="task.id"
          :class="['task-card', `task-card--${cardColors[index % cardColors.length]}`]"
          :style="{ 
            animationDelay: `${index * 0.1}s`
          }"
          @click.stop="goToDetail(task.id || task.taskId)"
        >
          <div class="card-pattern"></div>
          
          <!-- Card Header -->
          <div class="card-header">
            <div class="card-user">
              <MaxAvatar 
                :src="task.publisherAvatar || task.publisher?.avatar" 
                :alt="task.publisherName || task.publisher?.nickname"
                size="sm"
                :color="cardColors[index % cardColors.length]"
              />
              <div class="user-info">
                <span class="user-name">{{ task.publisherName || task.publisher?.nickname || '匿名用户' }}</span>
                <span class="post-time">{{ formatTime(task.createTime) }}</span>
              </div>
            </div>
            
            <!-- Bounty -->
            <div class="card-bounty">
              <span class="bounty-label">赏金</span>
              <span class="bounty-value">¥{{ task.bounty }}</span>
            </div>
          </div>
          
          <!-- Card Content -->
          <div class="card-content">
            <h3 class="card-title ellipsis-2">{{ task.title }}</h3>
            <p v-if="task.description" class="card-desc ellipsis-2">
              {{ task.description }}
            </p>
          </div>
          
          <!-- Card Footer -->
          <div class="card-footer">
            <div class="card-tags">
              <MaxBadge 
                :color="getCategoryColor(task.category)" 
                size="sm"
                variant="outline"
              >
                {{ getCategoryLabel(task.category) }}
              </MaxBadge>
              <MaxBadge 
                v-if="task.isUrgent" 
                color="orange" 
                size="sm"
                icon="🔥"
              >
                加急
              </MaxBadge>
            </div>
            
            <div class="card-meta">
              <span v-if="task.distance" class="meta-item">
                📍 {{ formatDistance(task.distance) }}
              </span>
              <span class="meta-item">
                👁️ {{ task.viewCount || 0 }}
              </span>
            </div>
          </div>
          
          <!-- Decorations -->
          <span class="card-deco card-deco--1">✨</span>
          <span class="card-deco card-deco--2">💫</span>
        </div>
        
        <!-- Loading More -->
        <div v-if="loading" class="loading-more">
          <span class="loading-emoji">✨</span>
          <span class="loading-emoji">💫</span>
          <span class="loading-emoji">⚡</span>
          <span class="loading-text">加载中...</span>
        </div>
        
        <!-- Finished -->
        <div v-else-if="finished" class="load-finished">
          <span>🎉</span>
          <span>没有更多任务啦 ~</span>
          <span>🎉</span>
        </div>
      </template>
    </div>

    <!-- Campus Picker Popup -->
    <MaxPopup v-model="showCampusPicker" title="选择校区" position="bottom">
      <div class="campus-list">
        <button
          v-for="campus in campusOptions"
          :key="campus.value"
          :class="['campus-option', { 'campus-option--active': currentCampus === campus.value }]"
          @click="onCampusSelect(campus)"
        >
          <span>{{ campus.name }}</span>
          <span v-if="currentCampus === campus.value" class="check-icon">✓</span>
        </button>
      </div>
    </MaxPopup>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onActivated, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { useTaskStore } from '@/stores/task'
import { taskApi } from '@/api/task'
import { geoApi, getCurrentLocation, formatDistance } from '@/api/geo'
import { recommendApi } from '@/api/recommend'
import { MaxButton, MaxBadge, MaxAvatar, MaxPopup, FloatingDecorations } from '@/components/ui'
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const router = useRouter()
const userStore = useUserStore()
const taskStore = useTaskStore()

// State
const activeTab = ref('recommend')
const refreshing = ref(false)
const loading = ref(false)
const finished = ref(false)
const firstLoading = ref(true)
const isTabSwitching = ref(false)
const showCampusPicker = ref(false)
const currentCampus = ref('')
const hasInitialized = ref(false)
const listRef = ref(null)

// LBS State
const userLocation = ref(null)
const locationError = ref('')
const nearbyList = ref([])
const recommendList = ref([])

// Computed
const taskList = computed(() => taskStore.taskList)
const unreadCount = computed(() => userStore.unreadCount)

// Tab configuration
const tabList = [
  { name: 'recommend', title: '推荐', icon: '⭐' },
  { name: 'createTime', title: '最新', icon: '🆕' },
  { name: 'bounty', title: '高赏', icon: '💰' },
  { name: 'nearby', title: '附近', icon: '📍' }
]

const tabColors = ['#FF3AF2', '#00F5D4', '#FFE600', '#FF6B35', '#7B2FFF']
const cardColors = ['pink', 'cyan', 'yellow', 'orange', 'purple']

// Campus options
const campusOptions = [
  { name: '全部校区', value: '' },
  { name: '紫荆公寓', value: '紫荆公寓' },
  { name: '学研大厦', value: '学研大厦' },
  { name: '西区宿舍', value: '西区宿舍' },
  { name: '东区宿舍', value: '东区宿舍' }
]

// Indicator style
const indicatorStyle = computed(() => {
  const index = tabList.findIndex(t => t.name === activeTab.value)
  return {
    left: `${index * 25}%`,
    backgroundColor: tabColors[index % tabColors.length]
  }
})

// Category helpers
const categoryMap = {
  EXPRESS: { label: '快递代取', color: 'pink' },
  FOOD: { label: '外卖代买', color: 'orange' },
  STUDY: { label: '学习互助', color: 'purple' },
  ERRANDS: { label: '跑腿代办', color: 'cyan' },
  OTHER: { label: '其他', color: 'yellow' }
}

function getCategoryLabel(category) {
  return categoryMap[category]?.label || '其他'
}

function getCategoryColor(category) {
  return categoryMap[category]?.color || 'yellow'
}

function formatTime(time) {
  if (!time) return ''
  return dayjs(time).fromNow()
}

// Load recommended tasks
async function loadRecommendedTasks() {
  loading.value = true
  try {
    const res = await recommendApi.getRecommendedTasks(20)
    if (res.code === 200 && res.data) {
      recommendList.value = res.data
      taskStore.setTasks(res.data, res.data.length)
    }
    finished.value = true
  } catch (error) {
    console.error('加载推荐失败:', error)
    const res = await recommendApi.getHotTasks(20)
    if (res.code === 200) {
      recommendList.value = res.data || []
      taskStore.setTasks(res.data || [], res.data?.length || 0)
    }
    finished.value = true
  } finally {
    loading.value = false
    firstLoading.value = false
  }
}

// Load nearby tasks
async function loadNearbyTasks() {
  loading.value = true
  try {
    if (!userLocation.value) {
      try {
        const loc = await getCurrentLocation()
        userLocation.value = loc
        locationError.value = ''
      } catch (e) {
        locationError.value = e.message
        userLocation.value = { latitude: 39.997, longitude: 116.327 }
      }
    }
    
    const res = await geoApi.getNearbyTasks(
      userLocation.value.latitude,
      userLocation.value.longitude,
      3000,
      30
    )
    
    if (res.code === 200 && res.data) {
      nearbyList.value = res.data
      taskStore.setTasks(res.data, res.data.length)
    }
    finished.value = true
  } catch (error) {
    console.error('加载附近任务失败:', error)
    finished.value = true
  } finally {
    loading.value = false
    firstLoading.value = false
  }
}

// Load more (pagination)
async function loadMore() {
  if (activeTab.value === 'recommend') {
    return loadRecommendedTasks()
  }
  if (activeTab.value === 'nearby') {
    return loadNearbyTasks()
  }
  
  if (loading.value || finished.value) return
  
  loading.value = true
  
  try {
    const res = await taskApi.getList({
      page: taskStore.page,
      pageSize: taskStore.pageSize,
      sortBy: activeTab.value,
      campus: currentCampus.value || undefined,
      status: 'OPEN'
    })
    
    if (res.code === 200) {
      const list = res.data.list || []
      const total = res.data.total || 0
      taskStore.appendTasks(list, total)
      finished.value = list.length === 0 || taskStore.taskList.length >= total
    } else {
      finished.value = true
    }
  } catch (error) {
    finished.value = true
  } finally {
    loading.value = false
    firstLoading.value = false
  }
}

// Refresh
async function onRefresh() {
  finished.value = false
  taskStore.resetList()
  await loadMore()
  refreshing.value = false
}

// Tab change
let tabSwitchTimer = null
function onTabChange(name) {
  if (isTabSwitching.value || activeTab.value === name) return
  
  if (tabSwitchTimer) clearTimeout(tabSwitchTimer)
  
  isTabSwitching.value = true
  activeTab.value = name
  
  tabSwitchTimer = setTimeout(async () => {
    finished.value = false
    loading.value = false
    taskStore.page = 1
    taskStore.resetList()
    await loadMore()
    isTabSwitching.value = false
  }, 100)
}

// Campus select
function onCampusSelect(item) {
  currentCampus.value = item.value
  showCampusPicker.value = false
  finished.value = false
  loading.value = false
  taskStore.page = 1
  taskStore.resetList()
  loadMore()
}

// Scroll handler
function handleScroll(e) {
  if (loading.value || finished.value) return
  
  const { scrollTop, scrollHeight, clientHeight } = e.target
  if (scrollHeight - scrollTop - clientHeight < 100) {
    loadMore()
  }
}

// Navigation
function goToSearch() {
  router.push('/search')
}

function goToMessages() {
  router.push('/messages')
}

function goToDetail(taskId) {
  console.log('Go to detail:', taskId)
  if (!taskId) return
  router.push(`/task/${taskId}`)
}

// Initialize
function initLoad() {
  if (hasInitialized.value && taskList.value.length > 0) return
  hasInitialized.value = true
  firstLoading.value = true
  finished.value = false
  taskStore.resetList()
  loadMore()
}

onMounted(() => {
  initLoad()
})

onActivated(() => {
  if (taskList.value.length === 0 && !loading.value && !firstLoading.value) {
    finished.value = false
    loadMore()
  }
})
</script>

<style lang="scss" scoped>
.task-hall {
  min-height: 100vh;
  padding-bottom: 90px;
  position: relative;
}

// Header
.hall-header {
  position: sticky;
  top: 0;
  z-index: 100;
  padding: $space-4;
  padding-top: calc($space-4 + env(safe-area-inset-top));
  background: rgba($void-light, 0.95);
  backdrop-filter: blur(20px);
  border-bottom: $border-base solid $accent-1;
  overflow: hidden;

  .header-pattern {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    @include pattern-stripes($accent-3, 45deg);
    opacity: 0.1;
    pointer-events: none;
  }
}

.header-main {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: $space-4;
  position: relative;
  z-index: 1;
}

.header-title {
  display: flex;
  align-items: center;
  gap: $space-2;

  h1 {
    margin: 0;
  }

  .title-emoji {
    font-size: $text-3xl;
  }
}

.campus-btn {
  display: flex;
  align-items: center;
  gap: $space-2;
  padding: $space-2 $space-4;
  background: rgba($accent-1, 0.15);
  border: 2px solid $accent-1;
  border-radius: $radius-full;
  color: $accent-1;
  font-family: $font-heading;
  font-size: $text-sm;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    background: $accent-1;
    color: $void;
  }

  .campus-arrow {
    font-size: 10px;
  }
}

.search-bar {
  display: flex;
  align-items: center;
  gap: $space-3;
  padding: $space-3 $space-4;
  background: rgba($void, 0.5);
  border: $border-base solid $accent-2;
  border-radius: $radius-full;
  cursor: pointer;
  transition: all 0.2s ease;
  position: relative;
  z-index: 1;

  &:hover {
    border-color: $accent-1;
    box-shadow: $glow-cyan;
  }

  .search-icon {
    font-size: $text-lg;
  }

  .search-placeholder {
    flex: 1;
    color: rgba($foreground, 0.5);
    font-size: $text-sm;
  }
}

.message-btn {
  position: relative;
  width: 36px;
  height: 36px;
  background: rgba($accent-1, 0.2);
  border: 2px solid $accent-1;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    background: $accent-1;
    transform: scale(1.1);
  }

  .message-badge {
    position: absolute;
    top: -4px;
    right: -4px;
    min-width: 16px;
    height: 16px;
    padding: 0 4px;
    background: $accent-4;
    border: 2px solid $void;
    border-radius: 8px;
    font-size: 10px;
    font-weight: 800;
    color: $foreground;
    display: flex;
    align-items: center;
    justify-content: center;
  }
}

// Tabs
.tabs-container {
  position: sticky;
  top: 120px;
  z-index: 99;
  background: rgba($void-light, 0.9);
  backdrop-filter: blur(20px);
  padding: $space-2 $space-4;
  border-bottom: 2px solid rgba($foreground, 0.1);
}

.tabs-scroll {
  display: flex;
  position: relative;
}

.tab-btn {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: $space-1;
  padding: $space-3;
  background: transparent;
  border: none;
  cursor: pointer;
  transition: all 0.3s ease;

  .tab-icon {
    font-size: $text-xl;
    transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  }

  .tab-label {
    font-family: $font-heading;
    font-size: $text-xs;
    font-weight: 700;
    text-transform: uppercase;
    letter-spacing: 0.05em;
    color: rgba($foreground, 0.5);
    transition: all 0.3s ease;
  }

  &--active {
    .tab-icon {
      transform: scale(1.2);
    }

    .tab-label {
      color: var(--tab-color);
    }
  }
}

.tabs-indicator {
  position: absolute;
  bottom: 0;
  width: 25%;
  height: 4px;
  border-radius: 2px;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  box-shadow: 0 0 10px currentColor;
}

// Task List
.task-list {
  padding: $space-5;
  padding-top: $space-8;
  display: flex;
  flex-direction: column;
  gap: $space-8;
  max-height: calc(100vh - 200px);
  overflow-y: auto;
  position: relative;
  z-index: 1;
}

// Skeleton
.task-skeleton {
  background: rgba($void-light, 0.6);
  border: $border-base solid rgba($accent-5, 0.3);
  border-radius: $radius-2xl;
  padding: $space-5;
  animation: pulse 1.5s ease-in-out infinite;

  .skeleton-header {
    display: flex;
    align-items: center;
    gap: $space-3;
    margin-bottom: $space-4;
  }

  .skeleton-avatar {
    width: 40px;
    height: 40px;
    border-radius: 50%;
    background: rgba($accent-5, 0.2);
  }

  .skeleton-info {
    flex: 1;
    display: flex;
    flex-direction: column;
    gap: $space-2;
  }

  .skeleton-line {
    height: 12px;
    background: rgba($accent-5, 0.2);
    border-radius: 6px;

    &--short { width: 40%; }
    &--medium { width: 70%; }
    &--long { width: 90%; }
  }

  .skeleton-content {
    display: flex;
    flex-direction: column;
    gap: $space-2;
  }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.6; }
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
    margin-bottom: $space-2;
  }

  .empty-text {
    color: rgba($foreground, 0.6);
    margin-bottom: $space-6;
  }
}

// Task Card
.task-card {
  position: relative;
  background: rgba($void-light, 0.9);
  backdrop-filter: blur(12px);
  border: $border-base solid;
  border-radius: $radius-2xl;
  padding: $space-6 $space-5;
  cursor: pointer;
  transition: all 0.3s ease;
  animation: slideUp 0.5s ease forwards;
  opacity: 0;
  overflow: visible;
  z-index: 10;

  .card-pattern {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    @include pattern-dots($accent-2, 20px);
    opacity: 0.08;
    pointer-events: none;
  }

  .card-deco {
    position: absolute;
    opacity: 0;
    transition: all 0.3s ease;
    pointer-events: none;

    &--1 {
      top: -8px;
      right: 12px;
      font-size: 16px;
    }

    &--2 {
      bottom: -8px;
      left: 12px;
      font-size: 14px;
    }
  }

  &:hover {
    transform: translateY(-4px) scale(1.01) !important;

    .card-deco {
      opacity: 1;
    }
  }

  // Color variants
  &--pink {
    border-color: $accent-1;
    box-shadow: 4px 4px 0 $accent-3, 8px 8px 0 $accent-5;
  }

  &--cyan {
    border-color: $accent-2;
    box-shadow: 4px 4px 0 $accent-4, 8px 8px 0 $accent-1;
  }

  &--yellow {
    border-color: $accent-3;
    box-shadow: 4px 4px 0 $accent-1, 8px 8px 0 $accent-5;
  }

  &--orange {
    border-color: $accent-4;
    box-shadow: 4px 4px 0 $accent-2, 8px 8px 0 $accent-5;
  }

  &--purple {
    border-color: $accent-5;
    box-shadow: 4px 4px 0 $accent-1, 8px 8px 0 $accent-2;
  }
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: $space-4;
  position: relative;
  z-index: 1;
}

.card-user {
  display: flex;
  align-items: center;
  gap: $space-3;
}

.user-info {
  display: flex;
  flex-direction: column;
  gap: 2px;

  .user-name {
    font-family: $font-heading;
    font-size: $text-base;
    font-weight: 700;
    color: $foreground;
  }

  .post-time {
    font-size: $text-sm;
    color: rgba($foreground, 0.6);
  }
}

.card-bounty {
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
    letter-spacing: 0.1em;
    color: rgba($accent-3, 0.9);
  }

  .bounty-value {
    font-family: $font-heading;
    font-size: $text-2xl;
    font-weight: 800;
    color: $accent-3;
    @include text-shadow('sm');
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

.card-tags {
  display: flex;
  gap: $space-2;
  flex-wrap: wrap;
}

.card-meta {
  display: flex;
  gap: $space-4;

  .meta-item {
    font-size: $text-sm;
    color: rgba($foreground, 0.6);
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

    &:nth-child(2) { animation-delay: 0.2s; }
    &:nth-child(3) { animation-delay: 0.4s; }
  }

  .loading-text {
    font-family: $font-heading;
    font-weight: 700;
    text-transform: uppercase;
    color: rgba($foreground, 0.6);
    margin-left: $space-2;
  }
}

@keyframes bounce {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-10px); }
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
  letter-spacing: 0.1em;
  color: rgba($foreground, 0.4);
}

// Campus Picker
.campus-list {
  display: flex;
  flex-direction: column;
  gap: $space-2;
}

.campus-option {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: $space-4;
  background: rgba($void, 0.5);
  border: 2px solid transparent;
  border-radius: $radius-xl;
  font-family: $font-heading;
  font-size: $text-base;
  font-weight: 700;
  color: $foreground;
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    border-color: $accent-1;
    background: rgba($accent-1, 0.1);
  }

  &--active {
    border-color: $accent-2;
    background: rgba($accent-2, 0.15);
    color: $accent-2;
  }

  .check-icon {
    color: $accent-2;
    font-size: $text-lg;
  }
}
</style>
