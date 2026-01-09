<template>
  <div class="orders-page">
    <van-nav-bar title="我的订单" />
    
    <!-- Tab 切换 -->
    <van-tabs 
      v-model:active="activeTab" 
      color="#FF5722"
      class="sticky-tabs"
      @change="onTabChange"
    >
      <van-tab title="我接的单" name="RECEIVED" />
      <van-tab title="我发布的" name="PUBLISHED" />
    </van-tabs>
    
    <!-- 状态筛选 -->
    <div class="status-filter">
      <span 
        v-for="status in statusOptions"
        :key="status.value"
        :class="['filter-item', { active: currentStatus === status.value }]"
        @click="currentStatus = status.value"
      >
        {{ status.label }}
      </span>
    </div>
    
    <!-- 订单列表 -->
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <!-- 首次加载骨架屏 -->
      <template v-if="firstLoading">
        <div class="loading-state">
          <van-loading type="spinner" size="24" />
          <span>加载中...</span>
        </div>
      </template>
      
      <!-- 空状态 - 在非加载且列表为空时显示 -->
      <template v-else-if="!loading && !firstLoading && orderList.length === 0">
        <div class="empty-state">
          <div class="empty-icon">📭</div>
          <p class="empty-text">{{ emptyText }}</p>
          <van-button 
            v-if="activeTab === 'RECEIVED'" 
            type="primary" 
            round 
            size="small"
            @click="goToHall"
          >
            去接单
          </van-button>
        </div>
      </template>
      
      <!-- 订单列表 -->
      <van-list
        v-else
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多订单了"
        @load="loadMore"
      >
        <OrderCard 
          v-for="order in orderList"
          :key="order.orderId || order.id"
          :order="order"
          :role="activeTab"
          @click="goToDetail(order.orderId || order.id)"
          @complete="handleComplete(order)"
          @chat="handleChat(order)"
          @cancel="handleCancel(order)"
          @review="handleReview(order)"
          @delete="handleDelete(order)"
        />
      </van-list>
    </van-pull-refresh>
    
    <!-- 评价弹窗 -->
    <van-dialog 
      v-model:show="showReviewDialog"
      title="评价订单"
      show-cancel-button
      :before-close="onReviewDialogClose"
    >
      <div class="review-dialog-content">
        <div class="rate-section">
          <span class="label">服务评分</span>
          <van-rate v-model="reviewForm.score" :size="24" color="#FF5722" />
        </div>
        <van-field
          v-model="reviewForm.content"
          type="textarea"
          placeholder="请输入您的评价..."
          rows="3"
          maxlength="200"
          show-word-limit
        />
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Toast, showConfirmDialog } from 'vant'
import { orderApi } from '@/api/order'
import { taskApi } from '@/api/task'
import OrderCard from './components/OrderCard.vue'

const router = useRouter()
const route = useRoute()

// 状态
const activeTab = ref('RECEIVED')
const currentStatus = ref('ALL')
const orderList = ref([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
const page = ref(1)
const firstLoading = ref(true) // 首次加载标记

// 评价弹窗状态
const showReviewDialog = ref(false)
const currentReviewOrder = ref(null)
const reviewForm = ref({
  score: 5,
  content: ''
})

// 状态选项
const statusOptions = [
  { value: 'ALL', label: '全部' },
  { value: 'IN_PROGRESS', label: '进行中' },
  { value: 'COMPLETED', label: '已完成' },
  { value: 'CANCELLED', label: '已取消' }
]

// 空状态文案
const emptyText = computed(() => {
  if (activeTab.value === 'RECEIVED') {
    return '还没有接过任务\n快去任务大厅看看吧'
  }
  return '还没有发布任务\n点击底部"+"发布第一个任务'
})

// 加载订单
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
      
      // 判断是否加载完成
      if (list.length === 0 || orderList.value.length >= total) {
        finished.value = true
      }
    } else {
      // 接口返回错误码
      finished.value = true
      Toast.fail(res.message || '加载失败')
    }
  } catch (error) {
    finished.value = true
    Toast.fail('网络错误，请重试')
  } finally {
    // 关键修复：无论成功失败，都要停止 loading 状态
    loading.value = false
    firstLoading.value = false
  }
}

// 下拉刷新
async function onRefresh() {
  page.value = 1
  finished.value = false
  orderList.value = [] // 清空列表
  await loadMore()
  refreshing.value = false
}

// Tab 切换
function onTabChange() {
  orderList.value = []
  page.value = 1
  finished.value = false
  firstLoading.value = true
  loadMore()
}

// 状态筛选变化
watch(currentStatus, () => {
  orderList.value = []
  page.value = 1
  finished.value = false
  firstLoading.value = true
  loadMore()
})

// 组件挂载时加载数据
onMounted(() => {
  // 从路由参数中读取初始 Tab
  const queryType = route.query.type
  if (queryType === 'PUBLISHED' || queryType === 'RECEIVED') {
    activeTab.value = queryType
  }
  
  // 从路由参数中读取初始状态筛选
  const queryStatus = route.query.status
  if (queryStatus && statusOptions.find(s => s.value === queryStatus)) {
    currentStatus.value = queryStatus
  }
  
  loadMore()
})

// 监听路由参数变化
watch(() => route.query, (newQuery) => {
  if (newQuery.type && (newQuery.type === 'PUBLISHED' || newQuery.type === 'RECEIVED')) {
    if (activeTab.value !== newQuery.type) {
      activeTab.value = newQuery.type
      onTabChange()
    }
  }
}, { immediate: false })

// 跳转详情
function goToDetail(orderId) {
  router.push(`/order/${orderId}`)
}

// 取消任务
async function handleCancel(order) {
  try {
    await showConfirmDialog({
      title: '确认取消',
      message: '确定要取消该任务吗？取消后赏金将退回账户。',
      confirmButtonColor: '#FF5722'
    })
    
    const taskId = order.orderId || order.taskId || order.id
    const res = await taskApi.cancel(taskId)
    
    if (res.code === 200 || res.success === true) {
      Toast.success('任务已取消，赏金将退回账户')
      
      // 实时更新订单状态为已取消（立即反映在UI上）
      const targetOrder = orderList.value.find(o => (o.orderId || o.taskId || o.id) === taskId)
      if (targetOrder) {
        targetOrder.status = 4
        targetOrder.statusCode = 'CANCELLED'
      }
      
      // 如果当前筛选的是进行中或待抢单，则从列表中移除
      if (currentStatus.value === 'IN_PROGRESS' || currentStatus.value === 'WAITING') {
        const index = orderList.value.findIndex(o => (o.orderId || o.taskId || o.id) === taskId)
        if (index > -1) {
          orderList.value.splice(index, 1)
        }
      }
    } else {
      Toast.fail(res.message || '取消失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      Toast.fail('取消失败，请重试')
    }
  }
}

// 完成订单
async function handleComplete(order) {
  const buttonText = activeTab.value === 'RECEIVED' ? '确认送达' : '确认收货'
  const message = activeTab.value === 'RECEIVED' 
    ? '确认已将物品送达发布者？' 
    : '确认已收到接单者的服务？赏金将支付给接单者。'
  
  try {
    await showConfirmDialog({
      title: buttonText,
      message,
      confirmButtonColor: '#FF5722'
    })
    
    const taskId = order.orderId || order.taskId || order.id
    
    if (activeTab.value === 'RECEIVED') {
      // 接单者提交完成
      const res = await taskApi.submit(taskId, {})
      if (res.code === 200 || res.success === true) {
        Toast.success('已提交，等待发布者确认')
        // 立即更新本地状态
        const targetOrder = orderList.value.find(o => (o.orderId || o.taskId || o.id) === taskId)
        if (targetOrder) {
          targetOrder.status = 2  // PENDING_REVIEW
          targetOrder.statusCode = 'PENDING_REVIEW'
        }
      } else {
        Toast.fail(res.message || '提交失败')
      }
    } else {
      // 发布者确认完成
      const res = await taskApi.confirm(taskId)
      if (res.code === 200 || res.success === true) {
        Toast.success('任务已完成，赏金已支付')
        // 立即更新本地状态
        const targetOrder = orderList.value.find(o => (o.orderId || o.taskId || o.id) === taskId)
        if (targetOrder) {
          targetOrder.status = 3  // COMPLETED
          targetOrder.statusCode = 'COMPLETED'
        }
      } else {
        Toast.fail(res.message || '确认失败')
      }
    }
  } catch (error) {
    if (error !== 'cancel') {
      Toast.fail('操作失败，请重试')
    }
  }
}

// 私聊
function handleChat(order) {
  const publisherId = order.publisherId || order.publisher?.id
  const taskId = order.orderId || order.id
  if (publisherId) {
    router.push({
      path: '/chat',
      query: { userId: publisherId, taskId }
    })
  } else {
    Toast('私聊功能开发中...')
  }
}

// 打开评价弹窗
function handleReview(order) {
  currentReviewOrder.value = order
  reviewForm.value = { score: 5, content: '' }
  showReviewDialog.value = true
}

// 评价弹窗关闭处理
async function onReviewDialogClose(action) {
  if (action === 'confirm') {
    if (!reviewForm.value.score) {
      Toast('请选择评分')
      return false
    }
    
    const taskId = currentReviewOrder.value?.orderId || currentReviewOrder.value?.id
    
    try {
      const res = await taskApi.addReview(taskId, {
        score: reviewForm.value.score,
        content: reviewForm.value.content || ''
      })
      
      if (res.code === 200) {
        Toast.success('评价成功')
        // 标记该订单已评价
        const order = orderList.value.find(o => (o.orderId || o.id) === taskId)
        if (order) {
          order.reviewed = true
        }
        return true
      } else {
        Toast.fail(res.message || '评价失败')
        return false
      }
    } catch (error) {
      Toast.fail('评价失败，请重试')
      return false
    }
  }
  return true
}

// 删除订单（调用后端API真正删除数据库记录）
async function handleDelete(order) {
  try {
    await showConfirmDialog({
      title: '确认删除',
      message: '确定要永久删除这条订单记录吗？此操作不可恢复。',
      confirmButtonColor: '#FF5722'
    })
    
    const taskId = order.orderId || order.taskId || order.id
    
    // 调用后端API删除
    const res = await taskApi.delete(taskId)
    
    if (res.code === 200) {
      // 从本地列表中移除
      const index = orderList.value.findIndex(o => (o.orderId || o.taskId || o.id) === taskId)
      if (index > -1) {
        orderList.value.splice(index, 1)
      }
      Toast.success('订单已删除')
    } else {
      Toast.fail(res.msg || res.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      Toast.fail('删除失败，请重试')
    }
  }
}

// 去任务大厅
function goToHall() {
  router.push('/')
}
</script>

<style lang="scss" scoped>
.orders-page {
  min-height: 100vh;
  background: $bg-color;
  padding-bottom: 70px;
}

// 修复 Tabs 滚动消失问题
.sticky-tabs {
  position: sticky;
  top: 46px; // nav-bar 高度
  z-index: 99;
  background: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(20px) saturate(180%);
  -webkit-backdrop-filter: blur(20px) saturate(180%);
}

.status-filter {
  display: flex;
  padding: 12px 16px;
  background: #fff;
  gap: 12px;
  overflow-x: auto;
  
  &::-webkit-scrollbar {
    display: none;
  }
  
  .filter-item {
    flex-shrink: 0;
    padding: 6px 14px;
    font-size: 13px;
    color: $text-secondary;
    background: $bg-color;
    border-radius: 16px;
    transition: all 0.2s;
    
    &.active {
      color: #fff;
      background: $primary-color;
    }
  }
}

.loading-state {
  padding: 80px 20px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  color: $text-secondary;
  font-size: 14px;
}

.empty-state {
  padding: 80px 20px;
  text-align: center;
  
  .empty-icon {
    font-size: 64px;
    margin-bottom: 16px;
  }
  
  .empty-text {
    color: $text-secondary;
    font-size: 14px;
    line-height: 1.6;
    white-space: pre-line;
    margin-bottom: 20px;
  }
}

.review-dialog-content {
  padding: 16px;
  
  .rate-section {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 16px;
    
    .label {
      font-size: 14px;
      color: $text-primary;
    }
  }
}
</style>
