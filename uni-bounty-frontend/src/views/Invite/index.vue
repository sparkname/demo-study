<template>
  <div class="invite-page">
    <van-nav-bar
      title="邀请有礼"
      left-text="返回"
      left-arrow
      @click-left="$router.back()"
      fixed
      placeholder
      class="nav-bar"
    />

    <!-- 顶部 Banner -->
    <div class="banner">
      <div class="banner-content">
        <h1>邀请好友</h1>
        <h2>各得 ¥5.00 奖励</h2>
        <p>每成功邀请一位好友完成首单任务，双方均可获得奖励</p>
      </div>
    </div>

    <!-- 邀请码卡片 -->
    <div class="code-card glass-card">
      <div class="card-title">我的专属邀请码</div>
      <div class="code-display" @click="copyCode">
        <span class="code">{{ inviteCode || '加载中...' }}</span>
        <van-icon name="description" class="copy-icon" />
      </div>
      <button class="share-btn" @click="copyCode">复制邀请码</button>
      <p class="hint">剩余邀请名额: {{ stats.remainingSlots || 0 }} 人</p>
    </div>

    <!-- 统计数据 -->
    <div class="stats-row">
      <div class="stat-item">
        <span class="value">{{ stats.totalInvited || 0 }}</span>
        <span class="label">已邀请人数</span>
      </div>
      <div class="stat-item">
        <span class="value">¥{{ stats.totalReward?.toFixed(2) || '0.00' }}</span>
        <span class="label">累计获得奖励</span>
      </div>
    </div>

    <!-- 邀请记录 -->
    <div class="records-section">
      <h3 class="section-title">邀请记录</h3>
      
      <div v-if="loading" class="loading-state">
        <van-loading type="spinner" color="#0066FF" />
      </div>
      
      <div v-else-if="records.length === 0" class="empty-state">
        <van-icon name="friends-o" size="48" color="#C7C7CC" />
        <p>暂无邀请记录，快去邀请好友吧！</p>
      </div>

      <div v-else class="record-list">
        <div v-for="record in records" :key="record.id" class="record-item glass-card">
          <div class="left">
            <div class="user-info">
              <span class="name">用户 ID: {{ record.inviteeId }}</span>
              <span class="time">{{ formatTime(record.createTime) }}</span>
            </div>
          </div>
          <div class="right">
            <span class="amount">+¥{{ record.rewardAmount.toFixed(2) }}</span>
            <span class="status" :class="getStatusClass(record.status)">
              {{ getStatusText(record.status) }}
            </span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { showToast, showSuccessToast } from 'vant'
import { userApi } from '@/api/user'
import { formatTime } from '@/utils/helpers'
import useClipboard from 'vue-clipboard3'

const { toClipboard } = useClipboard()

const inviteCode = ref('')
const stats = ref({})
const records = ref([])
const loading = ref(true)

async function loadData() {
  loading.value = true
  try {
    // 并行请求
    const [codeRes, statsRes, recordsRes] = await Promise.all([
      userApi.getInviteCode(),
      userApi.getInviteStats(),
      userApi.getInviteRecords()
    ])

    if (codeRes.code === 200) inviteCode.value = codeRes.data
    if (statsRes.code === 200) stats.value = statsRes.data
    if (recordsRes.code === 200) records.value = recordsRes.data

  } catch (error) {
    showToast('加载失败: ' + error.message)
  } finally {
    loading.value = false
  }
}

async function copyCode() {
  if (!inviteCode.value) return
  try {
    await toClipboard(inviteCode.value)
    showSuccessToast('复制成功')
  } catch (e) {
    showToast('复制失败')
  }
}

function getStatusText(status) {
  const map = { 0: '待发放', 1: '已发放', 2: '已失效' }
  return map[status] || '未知'
}

function getStatusClass(status) {
  const map = { 0: 'pending', 1: 'success', 2: 'fail' }
  return map[status] || ''
}

onMounted(() => {
  loadData()
})
</script>

<style lang="scss" scoped>
.invite-page {
  min-height: 100vh;
  background: #F5F5F7;
  padding-bottom: 40px;
}

.banner {
  background: linear-gradient(135deg, #0066FF 0%, #5E5CE6 100%);
  color: #fff;
  padding: 40px 24px 80px;
  text-align: center;
  border-bottom-left-radius: 30px;
  border-bottom-right-radius: 30px;
  
  h1 { margin: 0 0 10px; font-size: 32px; }
  h2 { margin: 0 0 16px; font-size: 24px; opacity: 0.9; }
  p { margin: 0; font-size: 14px; opacity: 0.8; }
}

.code-card {
  margin: -60px 20px 24px;
  background: #fff;
  border-radius: 20px;
  padding: 30px 20px;
  text-align: center;
  box-shadow: 0 10px 30px rgba(0,0,0,0.1);
  position: relative;
  z-index: 2;
  
  .card-title { font-size: 16px; color: #86868B; margin-bottom: 20px; }
  
  .code-display {
    background: #F2F2F7;
    border-radius: 12px;
    padding: 16px;
    margin-bottom: 24px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 10px;
    cursor: pointer;
    
    .code { font-size: 32px; font-weight: 800; color: #1D1D1F; letter-spacing: 2px; }
    .copy-icon { font-size: 20px; color: #0066FF; }
  }
  
  .share-btn {
    width: 100%;
    height: 50px;
    background: #0066FF;
    border: none;
    border-radius: 25px;
    color: #fff;
    font-size: 16px;
    font-weight: 600;
    margin-bottom: 12px;
    
    &:active { transform: scale(0.98); }
  }
  
  .hint { font-size: 12px; color: #86868B; margin: 0; }
}

.stats-row {
  display: flex;
  margin: 0 20px 30px;
  gap: 16px;
  
  .stat-item {
    flex: 1;
    background: #fff;
    padding: 20px;
    border-radius: 16px;
    text-align: center;
    box-shadow: 0 4px 12px rgba(0,0,0,0.05);
    
    .value { display: block; font-size: 24px; font-weight: 700; color: #1D1D1F; margin-bottom: 4px; }
    .label { font-size: 13px; color: #86868B; }
  }
}

.records-section {
  padding: 0 20px;
  
  .section-title { font-size: 18px; font-weight: 700; margin-bottom: 16px; padding-left: 4px; }
}

.loading-state, .empty-state {
  text-align: center;
  padding: 40px 0;
  color: #86868B;
  
  p { margin-top: 16px; font-size: 14px; }
}

.record-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.record-item {
  background: #fff;
  padding: 16px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  
  .user-info {
    display: flex;
    flex-direction: column;
    gap: 4px;
    
    .name { font-size: 15px; font-weight: 600; }
    .time { font-size: 12px; color: #86868B; }
  }
  
  .right {
    text-align: right;
    display: flex;
    flex-direction: column;
    align-items: flex-end;
    gap: 4px;
    
    .amount { font-size: 16px; font-weight: 700; color: #FF3B30; }
    .status { 
      font-size: 11px; 
      padding: 2px 6px; 
      border-radius: 4px;
      
      &.pending { background: #E5E5EA; color: #86868B; }
      &.success { background: #E0F8E9; color: #34C759; }
      &.fail { background: #FFEEEE; color: #FF3B30; }
    }
  }
}
</style>
