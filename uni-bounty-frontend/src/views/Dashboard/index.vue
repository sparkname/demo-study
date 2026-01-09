<template>
  <div class="dashboard-page">
    <!-- 头部 -->
    <div class="dashboard-header">
      <h1 class="page-title">📊 数据大屏</h1>
      <p class="page-subtitle">Uni-Bounty 运营数据中心</p>
      <p class="update-time">更新时间: {{ lastUpdateTime }}</p>
    </div>

    <!-- 核心指标卡片 -->
    <div class="metrics-grid">
      <div class="metric-card" v-for="metric in coreMetrics" :key="metric.label">
        <span class="metric-icon">{{ metric.icon }}</span>
        <div class="metric-info">
          <span class="metric-value">{{ metric.value }}</span>
          <span class="metric-label">{{ metric.label }}</span>
        </div>
      </div>
    </div>

    <!-- 图表区域 -->
    <div class="charts-container">
      <!-- 趋势图 -->
      <div class="chart-card">
        <div class="chart-header">
          <h3>📈 任务趋势</h3>
          <div class="chart-tabs">
            <span 
              v-for="tab in trendTabs" 
              :key="tab.value"
              :class="{ active: activeTrendTab === tab.value }"
              @click="changeTrendTab(tab.value)"
            >
              {{ tab.label }}
            </span>
          </div>
        </div>
        <div class="chart-body" ref="trendChartRef"></div>
      </div>

      <!-- 转化漏斗 -->
      <div class="chart-card">
        <div class="chart-header">
          <h3>🔻 转化漏斗</h3>
        </div>
        <div class="funnel-chart">
          <div 
            v-for="(item, index) in funnelData" 
            :key="item.stage"
            class="funnel-item"
            :style="{ 
              width: `${100 - index * 15}%`,
              background: funnelColors[index] 
            }"
          >
            <div class="funnel-content">
              <span class="funnel-stage">{{ item.stage }}</span>
              <span class="funnel-value">{{ item.value }}</span>
              <span class="funnel-rate">{{ item.rate }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 用户画像 -->
      <div class="chart-card">
        <div class="chart-header">
          <h3>👤 用户画像</h3>
        </div>
        <div class="portrait-grid">
          <div 
            v-for="item in portraitData" 
            :key="item.type"
            class="portrait-item"
          >
            <span class="portrait-icon">{{ item.icon }}</span>
            <span class="portrait-type">{{ item.type }}</span>
            <span class="portrait-count">{{ item.count }}人</span>
            <span class="portrait-desc">{{ item.description }}</span>
          </div>
        </div>
      </div>

      <!-- 分类分布 -->
      <div class="chart-card">
        <div class="chart-header">
          <h3>🥧 任务分类</h3>
        </div>
        <div class="chart-body" ref="categoryChartRef"></div>
      </div>

      <!-- 热门区域 -->
      <div class="chart-card">
        <div class="chart-header">
          <h3>🔥 热门区域 TOP5</h3>
        </div>
        <div class="hot-areas">
          <div 
            v-for="(area, index) in hotAreas" 
            :key="area.area"
            class="hot-area-item"
          >
            <span class="hot-rank" :class="`rank-${index + 1}`">{{ index + 1 }}</span>
            <span class="hot-name">{{ area.area }}</span>
            <span class="hot-count">{{ area.count }}个任务</span>
            <div class="hot-bar" :style="{ width: `${getBarWidth(area.count)}%` }"></div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, nextTick } from 'vue'
import { getOverview, getFunnel, getUserPortrait, getCategoryDistribution, getHeatmap, getTrend } from '@/api/analytics'
import * as echarts from 'echarts'

const lastUpdateTime = ref('')
const overviewData = ref({})
const funnelData = ref([])
const portraitData = ref([])
const categoryData = ref([])
const hotAreas = ref([])
const trendData = ref([])

const trendChartRef = ref(null)
const categoryChartRef = ref(null)
let trendChart = null
let categoryChart = null

const activeTrendTab = ref('7d')
const trendTabs = [
  { value: '7d', label: '7天' },
  { value: '30d', label: '30天' }
]

const funnelColors = ['#667eea', '#764ba2', '#f093fb', '#f5576c', '#ffd89b']

const coreMetrics = computed(() => {
  const today = overviewData.value?.today || {}
  const total = overviewData.value?.total || {}
  
  return [
    { icon: '💰', label: '今日GMV', value: `¥${today.gmv || 0}` },
    { icon: '📝', label: '今日发布', value: today.published || 0 },
    { icon: '🎯', label: '今日抢单', value: today.grabbed || 0 },
    { icon: '✅', label: '今日完成', value: today.completed || 0 },
    { icon: '📋', label: '累计任务', value: total.tasks || 0 },
    { icon: '⏳', label: '待处理', value: (total.waiting || 0) + (total.inProgress || 0) }
  ]
})

const getBarWidth = (count) => {
  const max = Math.max(...hotAreas.value.map(a => a.count), 1)
  return (count / max) * 100
}

const fetchData = async () => {
  try {
    // 获取总览数据
    const overviewRes = await getOverview()
    if (overviewRes.success) {
      overviewData.value = overviewRes
      lastUpdateTime.value = new Date().toLocaleString()
    }

    // 获取漏斗数据
    const funnelRes = await getFunnel('7d')
    if (funnelRes.success) {
      funnelData.value = funnelRes.funnel
    }

    // 获取用户画像
    const portraitRes = await getUserPortrait()
    if (portraitRes.success) {
      portraitData.value = portraitRes.portrait
    }

    // 获取分类分布
    const categoryRes = await getCategoryDistribution()
    if (categoryRes.success) {
      categoryData.value = categoryRes.data
      await nextTick()
      initCategoryChart()
    }

    // 获取热门区域
    const heatmapRes = await getHeatmap()
    if (heatmapRes.success) {
      hotAreas.value = heatmapRes.hotAreas || []
    }

    // 获取趋势数据
    await fetchTrendData()

  } catch (e) {
    console.error('获取数据失败', e)
  }
}

const fetchTrendData = async () => {
  try {
    const res = await getTrend(activeTrendTab.value, 'published')
    if (res.success) {
      trendData.value = res.data
      await nextTick()
      initTrendChart()
    }
  } catch (e) {
    console.error('获取趋势数据失败', e)
  }
}

const changeTrendTab = (tab) => {
  activeTrendTab.value = tab
  fetchTrendData()
}

const initTrendChart = () => {
  if (!trendChartRef.value) return
  
  if (!trendChart) {
    trendChart = echarts.init(trendChartRef.value)
  }

  const option = {
    tooltip: {
      trigger: 'axis'
    },
    grid: {
      left: '10%',
      right: '5%',
      bottom: '15%',
      top: '10%'
    },
    xAxis: {
      type: 'category',
      data: trendData.value.map(d => d.label),
      axisLabel: {
        color: '#999',
        fontSize: 10
      }
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        color: '#999'
      },
      splitLine: {
        lineStyle: {
          color: '#f0f0f0'
        }
      }
    },
    series: [{
      data: trendData.value.map(d => d.value),
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 8,
      lineStyle: {
        color: '#667eea',
        width: 3
      },
      itemStyle: {
        color: '#667eea'
      },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(102, 126, 234, 0.3)' },
          { offset: 1, color: 'rgba(102, 126, 234, 0.05)' }
        ])
      }
    }]
  }

  trendChart.setOption(option)
}

const initCategoryChart = () => {
  if (!categoryChartRef.value || categoryData.value.length === 0) return
  
  if (!categoryChart) {
    categoryChart = echarts.init(categoryChartRef.value)
  }

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} ({d}%)'
    },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['50%', '50%'],
      data: categoryData.value,
      label: {
        show: true,
        formatter: '{b}\n{d}%',
        fontSize: 11
      },
      itemStyle: {
        borderRadius: 6,
        borderColor: '#fff',
        borderWidth: 2
      },
      emphasis: {
        itemStyle: {
          shadowBlur: 10,
          shadowOffsetX: 0,
          shadowColor: 'rgba(0, 0, 0, 0.2)'
        }
      }
    }],
    color: ['#667eea', '#764ba2', '#f093fb', '#f5576c', '#ffd89b', '#4facfe']
  }

  categoryChart.setOption(option)
}

onMounted(() => {
  fetchData()
  
  // 自适应
  window.addEventListener('resize', () => {
    trendChart?.resize()
    categoryChart?.resize()
  })
})
</script>

<style scoped>
.dashboard-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #1a1a2e 0%, #16213e 100%);
  padding: 20px;
  padding-bottom: 100px;
}

.dashboard-header {
  text-align: center;
  padding: 20px 0 30px;
  color: white;
}

.page-title {
  font-size: 32px;
  font-weight: 700;
  margin: 0;
  background: linear-gradient(135deg, #667eea, #f093fb);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
}

.page-subtitle {
  font-size: 14px;
  color: rgba(255, 255, 255, 0.6);
  margin: 8px 0;
}

.update-time {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.4);
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-bottom: 20px;
}

.metric-card {
  background: rgba(255, 255, 255, 0.1);
  backdrop-filter: blur(10px);
  border-radius: 16px;
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.metric-icon {
  font-size: 28px;
}

.metric-info {
  display: flex;
  flex-direction: column;
}

.metric-value {
  font-size: 20px;
  font-weight: 700;
  color: white;
}

.metric-label {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.6);
}

.charts-container {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.chart-card {
  background: rgba(255, 255, 255, 0.05);
  backdrop-filter: blur(10px);
  border-radius: 16px;
  padding: 16px;
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.chart-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.chart-header h3 {
  font-size: 16px;
  font-weight: 600;
  color: white;
  margin: 0;
}

.chart-tabs {
  display: flex;
  gap: 8px;
}

.chart-tabs span {
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.6);
  cursor: pointer;
  transition: all 0.3s;
}

.chart-tabs span.active {
  background: #667eea;
  color: white;
}

.chart-body {
  height: 200px;
}

/* 漏斗图 */
.funnel-chart {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.funnel-item {
  height: 40px;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
}

.funnel-content {
  display: flex;
  align-items: center;
  gap: 12px;
  color: white;
  font-size: 12px;
}

.funnel-stage {
  font-weight: 600;
}

.funnel-value {
  font-weight: 700;
}

.funnel-rate {
  opacity: 0.8;
}

/* 用户画像 */
.portrait-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px;
}

.portrait-item {
  background: rgba(255, 255, 255, 0.1);
  border-radius: 12px;
  padding: 16px;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.portrait-icon {
  font-size: 32px;
  margin-bottom: 8px;
}

.portrait-type {
  font-size: 14px;
  font-weight: 600;
  color: white;
  margin-bottom: 4px;
}

.portrait-count {
  font-size: 18px;
  font-weight: 700;
  color: #667eea;
}

.portrait-desc {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.5);
  margin-top: 4px;
}

/* 热门区域 */
.hot-areas {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.hot-area-item {
  display: flex;
  align-items: center;
  gap: 12px;
  position: relative;
  padding: 12px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 8px;
  overflow: hidden;
}

.hot-rank {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  color: white;
  background: #666;
  flex-shrink: 0;
}

.hot-rank.rank-1 { background: #ffd700; }
.hot-rank.rank-2 { background: #c0c0c0; }
.hot-rank.rank-3 { background: #cd7f32; }

.hot-name {
  flex: 1;
  color: white;
  font-size: 14px;
}

.hot-count {
  color: rgba(255, 255, 255, 0.6);
  font-size: 12px;
}

.hot-bar {
  position: absolute;
  left: 0;
  bottom: 0;
  height: 3px;
  background: linear-gradient(90deg, #667eea, #764ba2);
  border-radius: 0 3px 3px 0;
}
</style>
