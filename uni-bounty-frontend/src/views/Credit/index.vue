<template>
  <div class="credit-page">
    <van-nav-bar
      title="我的信誉"
      left-arrow
      @click-left="$router.back()"
      fixed
      placeholder
      :border="false"
      class="nav-bar"
    />

    <!-- 顶部仪表盘卡片 -->
    <div class="dashboard-container animate-enter">
      <div class="credit-card glass-card" :style="cardStyle">
        <!-- 背景光效 -->
        <div class="glow-bg"></div>
        
        <div class="header-row">
          <span class="update-time">评估时间: {{ today }}</span>
          <van-icon name="question-o" class="help-icon" @click="showRules" />
        </div>

        <div class="gauge-area">
          <svg viewBox="0 0 200 120" class="gauge-svg">
            <!-- 定义渐变 -->
            <defs>
              <linearGradient id="scoreGradient" x1="0%" y1="0%" x2="100%" y2="0%">
                <stop offset="0%" :stop-color="themeColorLight" />
                <stop offset="100%" :stop-color="themeColor" />
              </linearGradient>
            </defs>
            
            <!-- 背景轨道 -->
            <path d="M 30 100 A 70 70 0 1 1 170 100" 
              class="track-path"
              fill="none" 
              stroke="rgba(255,255,255,0.2)" 
              stroke-width="12" 
              stroke-linecap="round"
            />
            
            <!-- 进度条 -->
            <path d="M 30 100 A 70 70 0 1 1 170 100" 
              class="progress-path"
              fill="none" 
              stroke="url(#scoreGradient)" 
              stroke-width="12" 
              stroke-linecap="round"
              :stroke-dasharray="maxDash"
              :stroke-dashoffset="currentDash"
            />
          </svg>
          
          <div class="score-content">
            <div class="score-label">信誉极好</div>
            <div class="score-value" ref="scoreEl">{{ displayScore }}</div>
            <div class="level-badge" :style="{ background: themeColor }">
              <van-icon name="medal-o" />
              <span>L{{ creditInfo.level || 1 }}</span>
            </div>
          </div>
        </div>

        <div class="bottom-info">
          <div class="info-item">
            <span class="label">当前等级</span>
            <span class="val">{{ creditLevelText }}</span>
          </div>
          <div class="driver"></div>
          <div class="info-item">
            <span class="label">击败用户</span>
            <span class="val">98%</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 变更记录区域 -->
    <div class="history-section animate-enter animate-delay-1">
      <div class="section-header">
        <h3 class="title">信誉足迹</h3>
        <span class="subtitle">最近6个月的信誉变更记录</span>
      </div>
      
      <div v-if="loading" class="loading-state">
        <van-loading type="spinner" color="#0066FF" vertical>加载中...</van-loading>
      </div>
      
      <div v-else-if="history.length === 0" class="empty-state">
        <img src="https://img01.yzcdn.cn/vant/empty-image-default.png" alt="Empty" />
        <p>暂无变更记录，继续保持！</p>
      </div>

      <div v-else class="timeline-list">
        <div v-for="(item, index) in history" :key="item.id" class="timeline-item">
          <div class="timeline-line" :class="{ 'is-last': index === history.length - 1 }"></div>
          <div class="timeline-dot" :class="item.delta > 0 ? 'dot-success' : 'dot-warn'"></div>
          
          <div class="timeline-content glass-card-sm active-scale">
            <div class="row-top">
              <span class="reason">{{ item.reason }}</span>
              <span class="delta" :class="item.delta > 0 ? 'text-success' : 'text-danger'">
                {{ item.delta > 0 ? '+' : '' }}{{ item.delta }}
              </span>
            </div>
            <div class="row-bottom">
              <span class="time">{{ formatTime(item.createTime) }}</span>
              <span class="balance-snapshot">分后 {{ calcSnapshot(index) }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 规则弹窗 -->
    <van-dialog v-model:show="showRulesDialog" title="信誉规则说明" theme="round-button">
      <div class="rules-content">
        <p>1. 初始信誉分为 100 分。</p>
        <p>2. <span class="highlight">完成任务</span> 且获好评，信誉分 +1。</p>
        <p>3. <span class="highlight warn">任务超时</span> 或违规取消，信誉分 -10。</p>
        <p>4. 信誉分低于 80 将无法接取高金额任务。</p>
        <p>5. 信誉分低于 60 将被限制接单。</p>
      </div>
    </van-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { showToast } from 'vant'
import { userApi } from '@/api/user'
import { formatTime } from '@/utils/helpers'
import dayjs from 'dayjs'

const creditInfo = ref({ score: 100, level: 1 })
const history = ref([])
const loading = ref(true)
const showRulesDialog = ref(false)
const displayScore = ref(0) // 用于动画显示的数字

const today = dayjs().format('MM-DD')
const maxDash = 220 // 圆弧总长度 (近似值，根据 path 计算 r=70, 弧长=PI*r ~= 220)

// 颜色主题
const themeColor = computed(() => {
  const s = creditInfo.value.score
  if (s >= 90) return '#34C759' // Green (优秀)
  if (s >= 80) return '#007AFF' // Blue (良好)
  if (s >= 60) return '#FF9500' // Orange (一般)
  return '#FF3B30' // Red (差)
})

const themeColorLight = computed(() => {
  const s = creditInfo.value.score
  if (s >= 90) return '#A0E8B2'
  if (s >= 80) return '#80BDFF'
  if (s >= 60) return '#FFD280'
  return '#FF9F9A'
})

const cardStyle = computed(() => ({
  background: `linear-gradient(135deg, ${themeColor.value} 0%, ${themeColor.value}DD 100%)`,
  boxShadow: `0 10px 30px -10px ${themeColor.value}66`
}))

const creditLevelText = computed(() => {
  const s = creditInfo.value.score
  if (s >= 95) return '至尊王者'
  if (s >= 90) return '信用极好'
  if (s >= 80) return '信用优秀'
  if (s >= 60) return '信用一般'
  return '信用较差'
})

// 计算进度条偏移量
const currentDash = computed(() => {
  // 分数 0-100 映射到 maxDash
  // 满分显示 100%
  const score = Math.max(0, Math.min(100, creditInfo.value.score))
  const percent = score / 100
  return maxDash * (1 - percent)
})

function showRules() {
  showRulesDialog.value = true
}

// 简单的历史快照计算（实际应由后端返回 snapshot，这里模拟）
function calcSnapshot(index) {
  // 这是一个估算，准确值需要后端支持
  // 假设当前是最新，往下推
  return '---'
}

async function loadData() {
  loading.value = true
  try {
    const [infoRes, historyRes] = await Promise.all([
      userApi.getCreditInfo(),
      userApi.getCreditHistory()
    ])

    if (infoRes.code === 200) creditInfo.value = infoRes.data
    // 如果没有 level 字段，根据分数算一个
    if (!creditInfo.value.level) {
       creditInfo.value.level = Math.floor(creditInfo.value.score / 20) + 1
    }
    
    if (historyRes.code === 200) history.value = historyRes.data

    // 启动分数动画
    animateScore(creditInfo.value.score)

  } catch (error) {
    showToast('加载失败: ' + error.message)
  } finally {
    loading.value = false
  }
}

function animateScore(target) {
  let start = 0
  const duration = 1000
  const startTime = Date.now()
  
  const tick = () => {
    const now = Date.now()
    const progress = Math.min((now - startTime) / duration, 1)
    // Ease out quart
    const ease = 1 - Math.pow(1 - progress, 4)
    
    displayScore.value = Math.floor(start + (target - start) * ease)
    
    if (progress < 1) {
      requestAnimationFrame(tick)
    }
  }
  tick()
}

onMounted(() => {
  loadData()
})
</script>

<style lang="scss" scoped>
.credit-page {
  min-height: 100vh;
  background: #F5F5F7;
  padding-bottom: 40px;
}

:deep(.nav-bar) {
  background: transparent;
  .van-nav-bar__title { color: #000; font-weight: 600; }
  .van-nav-bar__text, .van-icon { color: #000; }
}

// ============ Dashboard ============
.dashboard-container {
  padding: 60px 20px 20px; // Top padding for navbar
  
  .credit-card {
    position: relative;
    border-radius: 24px;
    padding: 24px;
    color: #fff;
    overflow: hidden;
    transition: all 0.5s ease;
    
    .glow-bg {
      position: absolute;
      top: -50%;
      right: -50%;
      width: 100%;
      height: 100%;
      background: radial-gradient(circle, rgba(255,255,255,0.2) 0%, transparent 60%);
      transform: rotate(45deg);
    }
    
    .header-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 10px;
      
      .update-time { font-size: 12px; opacity: 0.8; }
      .help-icon { font-size: 18px; opacity: 0.9; cursor: pointer; }
    }
    
    .gauge-area {
      position: relative;
      height: 140px;
      display: flex;
      justify-content: center;
      
      .gauge-svg {
        position: absolute;
        width: 220px;
        height: 100%;
        top: 0;
        
        .progress-path {
           transition: stroke-dashoffset 1s cubic-bezier(0.4, 0, 0.2, 1);
        }
      }
      
      .score-content {
        position: relative;
        z-index: 2;
        text-align: center;
        padding-top: 35px;
        
        .score-label { font-size: 14px; opacity: 0.9; margin-bottom: 4px; letter-spacing: 2px; }
        .score-value { font-size: 56px; font-weight: 800; line-height: 1; margin-bottom: 8px; font-family: 'DIN Alternate', sans-serif; text-shadow: 0 4px 10px rgba(0,0,0,0.1); }
        
        .level-badge {
          display: inline-flex;
          align-items: center;
          gap: 4px;
          padding: 4px 10px;
          border-radius: 20px;
          background: rgba(255,255,255,0.2);
          backdrop-filter: blur(5px);
          font-size: 12px;
          font-weight: 600;
          box-shadow: 0 2px 8px rgba(0,0,0,0.1);
        }
      }
    }
    
    .bottom-info {
      margin-top: 10px;
      background: rgba(0,0,0,0.1);
      border-radius: 16px;
      padding: 12px 20px;
      display: flex;
      justify-content: space-between;
      align-items: center;
      
      .driver { width: 1px; height: 20px; background: rgba(255,255,255,0.2); }
      
      .info-item {
        flex: 1;
        text-align: center;
        display: flex;
        flex-direction: column;
        
        .label { font-size: 11px; opacity: 0.7; margin-bottom: 2px; }
        .val { font-size: 14px; font-weight: 600; }
      }
    }
  }
}

// ============ History Section ============
.history-section {
  padding: 0 20px 40px;
  
  .section-header {
    margin-bottom: 20px;
    padding-left: 4px;
    
    .title { font-size: 20px; font-weight: 700; color: #1D1D1F; margin: 0 0 4px; }
    .subtitle { font-size: 13px; color: #86868B; }
  }
}

.timeline-list {
  position: relative;
}

.timeline-item {
  position: relative;
  padding-left: 24px; // Space for dot
  padding-bottom: 24px;
  
  .timeline-line {
    position: absolute;
    left: 7px; // Center of dot (assuming 14px dot)
    top: 18px;
    bottom: -18px; // Connect to next
    width: 2px;
    background: #E5E5EA;
    z-index: 1;
    
    &.is-last { display: none; }
  }
  
  .timeline-dot {
    position: absolute;
    left: 0;
    top: 0;
    width: 16px;
    height: 16px;
    border-radius: 50%;
    border: 3px solid #F5F5F7; // Gap
    box-shadow: 0 2px 4px rgba(0,0,0,0.1);
    z-index: 2;
    background: #C7C7CC;
    
    &.dot-success { background: #34C759; }
    &.dot-warn { background: #FF3B30; }
  }
  
  .timeline-content {
    background: #fff;
    border-radius: 16px;
    padding: 16px;
    box-shadow: 0 4px 12px rgba(0,0,0,0.03);
    
    .row-top {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 6px;
      
      .reason { font-size: 16px; font-weight: 600; color: #1D1D1F; }
      .delta { font-size: 18px; font-weight: 700; font-family: 'DIN Alternate', sans-serif; }
    }
    
    .row-bottom {
      display: flex;
      justify-content: space-between;
      align-items: center;
      font-size: 12px;
      color: #8E8E93;
    }
  }
}

.text-success { color: #34C759; }
.text-danger { color: #FF3B30; }

.active-scale {
  transition: transform 0.2s;
  &:active { transform: scale(0.98); }
}

.loading-state, .empty-state {
  text-align: center;
  padding: 40px 0;
  color: #8E8E93;
  
  img { width: 120px; margin-bottom: 16px; opacity: 0.5; }
  p { font-size: 14px; }
}

.rules-content {
  padding: 20px;
  font-size: 14px;
  line-height: 1.8;
  color: #333;
  
  .highlight { color: #007AFF; font-weight: 600; }
  .warn { color: #FF3B30; }
}

// Animations
.animate-enter {
  animation: fade-up 0.6s cubic-bezier(0.16, 1, 0.3, 1) forwards;
  opacity: 0;
  transform: translateY(20px);
}
.animate-delay-1 { animation-delay: 0.1s; }

@keyframes fade-up {
  to { opacity: 1; transform: translateY(0); }
}
</style>
