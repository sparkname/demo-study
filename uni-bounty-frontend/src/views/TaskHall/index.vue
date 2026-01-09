<template>
  <div class="task-hall">
    <!-- 吸顶头部 -->
    <div class="header glass-effect">
      <div class="header-top">
        <h1 class="ios-title-lg">校园悬赏</h1>
        <!-- 校区筛选 -->
        <div class="campus-filter" @click="showCampusPicker = true">
          <span>{{ currentCampus || '全部校区' }}</span>
          <van-icon name="arrow-down" />
        </div>
      </div>
      
      <!-- 搜索栏 -->
      <div class="search-bar" @click="goToSearch">
        <van-icon name="search" />
        <span class="placeholder">搜索任务、快递、代买...</span>
        <div class="message-btn" @click.stop="goToMessages">
          <span class="icon">🔔</span>
          <span v-if="unreadCount" class="badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
        </div>
      </div>
    </div>

    <!-- Tab 切换 -->
    <van-tabs 
      v-model:active="activeTab" 
      active-color="#0066FF"
      title-active-color="#1D1D1F"
      title-inactive-color="#86868B"
      background="transparent"
      class="glass-tabs sticky-tabs"
      @change="onTabChange"
    >
      <van-tab title="推荐" name="recommend" />
      <van-tab title="最新发布" name="createTime" />
      <van-tab title="赏金最高" name="bounty" />
      <van-tab title="附近" name="nearby" />
    </van-tabs>

    <!-- 任务列表 -->
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <!-- 骨架屏 - 首次加载时显示 -->
      <template v-if="firstLoading">
        <TaskCardSkeleton v-for="i in 5" :key="i" />
      </template>
      
      <!-- 空状态 -->
      <div v-else-if="taskList.length === 0" class="empty-state">
        <div class="empty-icon">🏖️</div>
        <p class="empty-text">暂无悬赏任务<br/>去喝杯咖啡吧 ☕️</p>
        <van-button 
          type="primary" 
          round 
          class="empty-action"
          @click="onRefresh"
        >
          刷新看看
        </van-button>
      </div>
      
      <!-- 任务列表 -->
      <van-list
        v-else
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多任务啦 ~"
        @load="loadMore"
      >
        <!-- 任务卡片 -->
        <TaskCard
          v-for="(task, index) in taskList"
          :key="task.id"
          :task="task"
          :index="index"
          @click="goToDetail(task.id)"
        />
      </van-list>
    </van-pull-refresh>

    <!-- 校区选择器 -->
    <van-action-sheet
      v-model:show="showCampusPicker"
      :actions="campusOptions"
      cancel-text="取消"
      @select="onCampusSelect"
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onActivated } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { useUserStore } from '@/stores/user'
import { useTaskStore } from '@/stores/task'
import { taskApi } from '@/api/task'
import { geoApi, getCurrentLocation, formatDistance } from '@/api/geo'
import { recommendApi } from '@/api/recommend'
import TaskCard from './components/TaskCard.vue'
import TaskCardSkeleton from './components/TaskCardSkeleton.vue'

const router = useRouter()
const userStore = useUserStore()
const taskStore = useTaskStore()

// 状态
const activeTab = ref('recommend') // 默认推荐Tab
const refreshing = ref(false)
const loading = ref(false)
const finished = ref(false)
const firstLoading = ref(true) // 首次加载标记
const isTabSwitching = ref(false) // Tab切换标记
const showCampusPicker = ref(false)
const currentCampus = ref('')
const hasInitialized = ref(false) // 防止重复初始化

// LBS 状态
const userLocation = ref(null) // { latitude, longitude }
const locationError = ref('')
const nearbyList = ref([]) // 附近任务列表
const recommendList = ref([]) // 推荐任务列表

// 任务列表
const taskList = computed(() => taskStore.taskList)
const unreadCount = computed(() => userStore.unreadCount)

// 校区选项
const campusOptions = [
  { name: '全部校区', value: '' },
  { name: '紫荆公寓', value: '紫荆公寓' },
  { name: '学研大厦', value: '学研大厦' },
  { name: '西区宿舍', value: '西区宿舍' },
  { name: '东区宿舍', value: '东区宿舍' }
]

// ============ 加载推荐任务 ============
async function loadRecommendedTasks() {
  loading.value = true
  try {
    const res = await recommendApi.getRecommendedTasks(20)
    if (res.code === 200 && res.data) {
      recommendList.value = res.data
      taskStore.setTasks(res.data, res.data.length)
    }
    finished.value = true // 推荐不分页
  } catch (error) {
    console.error('加载推荐失败:', error)
    // 降级到热门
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

// ============ 加载附近任务 ============
async function loadNearbyTasks() {
  loading.value = true
  
  try {
    // 获取用户位置
    if (!userLocation.value) {
      try {
        const loc = await getCurrentLocation()
        userLocation.value = loc
        locationError.value = ''
      } catch (e) {
        locationError.value = e.message
        showToast('获取位置失败: ' + e.message)
        // 用默认位置（校园中心）
        userLocation.value = { latitude: 39.997, longitude: 116.327 }
      }
    }
    
    const res = await geoApi.getNearbyTasks(
      userLocation.value.latitude,
      userLocation.value.longitude,
      3000,  // 3km 半径
      30     // 最多30条
    )
    
    if (res.code === 200 && res.data) {
      nearbyList.value = res.data
      taskStore.setTasks(res.data, res.data.length)
    }
    finished.value = true // 附近不分页
  } catch (error) {
    console.error('加载附近任务失败:', error)
    finished.value = true
  } finally {
    loading.value = false
    firstLoading.value = false
  }
}

// ============ 加载更多（常规分页） ============
async function loadMore() {
  // 特殊模式不走这里
  if (activeTab.value === 'recommend') {
    return loadRecommendedTasks()
  }
  if (activeTab.value === 'nearby') {
    return loadNearbyTasks()
  }
  
  // 防止重复加载
  if (loading.value || finished.value) return
  
  loading.value = true
  
  try {
    const res = await taskApi.getList({
      page: taskStore.page,
      pageSize: taskStore.pageSize,
      sortBy: activeTab.value,
      campus: currentCampus.value || undefined, // 空字符串时不传此参数
      status: 'OPEN'
    })
    
    if (res.code === 200) {
      const list = res.data.list || []
      const total = res.data.total || 0
      taskStore.appendTasks(list, total)
      // 判断是否加载完成
      finished.value = list.length === 0 || taskStore.taskList.length >= total
    } else {
      finished.value = true
    }
  } catch (error) {
    finished.value = true // 出错时也停止加载
  } finally {
    loading.value = false
    firstLoading.value = false
  }
}

// 下拉刷新
async function onRefresh() {
  // 先重置状态
  finished.value = false
  taskStore.resetList()
  await loadMore()
  refreshing.value = false
}

// Tab 切换 - 防抖处理
let tabSwitchTimer = null
function onTabChange(name) {
  if (isTabSwitching.value) return
  
  // 清除之前的定时器
  if (tabSwitchTimer) {
    clearTimeout(tabSwitchTimer)
  }
  
  isTabSwitching.value = true
  
  tabSwitchTimer = setTimeout(async () => {
    // 不调用 setFilters 避免重复 resetList
    finished.value = false
    taskStore.resetList()
    await loadMore()
    isTabSwitching.value = false
  }, 100)
}

// 校区筛选
function onCampusSelect(item) {
  currentCampus.value = item.value
  showCampusPicker.value = false
  // 直接刷新，不调用 setFilters 避免重复 resetList
  finished.value = false
  taskStore.resetList()
  loadMore()
}

// 跳转搜索页
function goToSearch() {
  router.push('/search')
}

// 跳转消息页
function goToMessages() {
  router.push('/messages')
}

// 跳转详情页
function goToDetail(taskId) {
  router.push(`/task/${taskId}`)
}

// 初始化加载
function initLoad() {
  if (hasInitialized.value && taskList.value.length > 0) {
    // 已经初始化过且有数据，不重复加载
    return
  }
  hasInitialized.value = true
  firstLoading.value = true
  finished.value = false
  taskStore.resetList()
  loadMore()
}

// 组件挂载时加载
onMounted(() => {
  initLoad()
})

// 从其他页面返回时 - 只在没有数据时才加载，避免无限刷新
onActivated(() => {
  // 如果列表为空且不在加载中，才触发加载
  if (taskList.value.length === 0 && !loading.value && !firstLoading.value) {
    finished.value = false
    loadMore()
  }
})
</script>

<style lang="scss" scoped>
.task-hall {
  min-height: 100vh;
  background: $bg-color;
  padding-bottom: 70px;
}

.header {
  position: sticky;
  top: 0;
  z-index: 100;
  // background is handled by .glass-effect
  padding: 12px 16px;
  padding-top: calc(12px + env(safe-area-inset-top));
  border-bottom: 0; // handled by glass-effect
}

// 修复 Tabs 滚动消失问题
.sticky-tabs {
  position: sticky;
  top: calc(118px + env(safe-area-inset-top)); // header 高度
  z-index: 99;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(20px) saturate(180%);
  -webkit-backdrop-filter: blur(20px) saturate(180%);
}

.header-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.search-bar {
  display: flex;
  align-items: center;
  background: rgba(118, 118, 128, 0.08); // Lighter styling
  border-radius: 12px;
  padding: 10px 12px;
  transition: all 0.3s ease;
  border: 1px solid transparent;
  
  &:active {
    opacity: 0.8;
    transform: scale(0.99);
  }

  // Focus state simulation
  &:hover {
    background: rgba(118, 118, 128, 0.12);
    border-color: rgba(0, 102, 255, 0.1);
  }
  
  .van-icon {
    color: $primary-color;
    font-size: 18px;
  }
  
  .placeholder {
    flex: 1;
    margin-left: 6px;
    color: $text-placeholder;
    font-size: 14px;
  }
  
  .message-btn {
    position: relative;
    padding: 0 4px;
    margin-left: 8px;
    
    .icon {
      font-size: 18px;
    }
    
    .badge {
      position: absolute;
      top: -6px;
      right: -6px;
      min-width: 16px;
      height: 16px;
      padding: 0 4px;
      font-size: 10px;
      color: #fff;
      background: $danger-color;
      border-radius: 8px;
      display: flex;
      align-items: center;
      justify-content: center;
      border: 1px solid #fff;
    }
  }
}

.campus-filter {
  display: inline-flex;
  align-items: center;
  padding: 6px 12px;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid rgba(0, 0, 0, 0.05);
  border-radius: 14px;
  color: $primary-color;
  font-size: 13px;
  font-weight: 500;
  
  .van-icon {
    margin-left: 4px;
    font-size: 12px;
  }
}

// Vant Tab 样式覆盖
:deep(.van-tabs__wrap) {
  background: rgba(255, 255, 255, 0.85);
  backdrop-filter: blur(20px) saturate(180%);
  -webkit-backdrop-filter: blur(20px) saturate(180%);
  border-bottom: 1px solid rgba(255, 255, 255, 0.4);
}

:deep(.van-tabs__line) {
  background: linear-gradient(90deg, #0066FF, #30ADFF);
  width: 20px !important;
  height: 4px !important;
  border-radius: 4px;
  bottom: 6px;
  box-shadow: 0 2px 6px rgba(0, 102, 255, 0.3);
}

:deep(.van-tab) {
  font-size: 15px;
  font-weight: 500;
  color: $text-secondary;
  transition: all 0.3s;
}

:deep(.van-tab--active) {
  font-weight: 600;
  font-size: 16px;
}

.empty-state {
  padding: 80px 20px;
  text-align: center;
  
  .empty-icon {
    font-size: 80px;
    margin-bottom: 16px;
  }
  
  .empty-text {
    color: $text-secondary;
    font-size: 14px;
    line-height: 1.6;
    margin-bottom: 24px;
  }
}
</style>
