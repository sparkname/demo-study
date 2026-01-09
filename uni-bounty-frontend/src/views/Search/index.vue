<template>
  <div class="search-page">
    <!-- 搜索头部 -->
    <div class="search-header">
      <div class="back-btn" @click="goBack">
        <van-icon name="arrow-left" size="20" />
      </div>
      <van-search
        v-model="keyword"
        placeholder="搜索任务、快递、代买..."
        show-action
        autofocus
        @search="onSearch"
        @cancel="goBack"
      />
    </div>
    
    <!-- 搜索前：热门搜索 -->
    <div v-if="!hasSearched" class="search-suggest">
      <div class="hot-search">
        <div class="section-title">
          <span>🔥 热门搜索</span>
        </div>
        <div class="tags">
          <span 
            v-for="item in hotSearch"
            :key="item"
            class="tag"
            @click="keyword = item; onSearch()"
          >
            {{ item }}
          </span>
        </div>
      </div>
      
      <div v-if="historySearch.length" class="history-search">
        <div class="section-title">
          <span>🕐 搜索历史</span>
          <span class="clear" @click="clearHistory">清空</span>
        </div>
        <div class="tags">
          <span 
            v-for="item in historySearch"
            :key="item"
            class="tag"
            @click="keyword = item; onSearch()"
          >
            {{ item }}
          </span>
        </div>
      </div>
    </div>
    
    <!-- 搜索结果 -->
    <div v-else class="search-results">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多结果了"
        @load="loadMore"
      >
        <TaskCard
          v-for="task in results"
          :key="task.id || task.taskId"
          :task="task"
          @click="goToDetail(task.id || task.taskId)"
        />
        
        <!-- 空状态 -->
        <div v-if="!loading && results.length === 0" class="empty-state">
          <div class="empty-icon">🔍</div>
          <p class="empty-text">未找到相关任务<br/>换个关键词试试吧</p>
        </div>
      </van-list>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { taskApi } from '@/api/task'
import TaskCard from '@/views/TaskHall/components/TaskCard.vue'

const router = useRouter()

// 状态
const keyword = ref('')
const hasSearched = ref(false)
const results = ref([])
const loading = ref(false)
const finished = ref(false)
const page = ref(1)

// 热门搜索
const hotSearch = ref([])

// 搜索历史（从本地存储读取）
const historySearch = ref(JSON.parse(localStorage.getItem('searchHistory') || '[]'))

// 获取热门搜索
async function fetchHotSearch() {
  try {
    const res = await taskApi.getHotSearch()
    if (res.code === 200) {
      hotSearch.value = res.data
    }
  } catch (error) {
    // 使用默认热门搜索
    hotSearch.value = ['快递代取', '食堂代买', '打印文件', '跑腿']
  }
}

// 搜索
function onSearch() {
  if (!keyword.value.trim()) return
  
  // 保存搜索历史
  saveHistory(keyword.value)
  
  hasSearched.value = true
  results.value = []
  page.value = 1
  finished.value = false
  loadMore()
}

// 修改 src/views/Search/index.vue 中的 loadMore 函数

async function loadMore() {
  if (loading.value || finished.value) return
  
  loading.value = true
  
  try {
    const res = await taskApi.search({
      keyword: keyword.value,
      page: page.value,
      pageSize: 20
    })
    
    if (res.code === 200) {
      // 🚨 关键修复在这里 🚨
      // 后端使用的是 MyBatis-Plus，数据在 records 字段里
      // 我们写得健壮一点：优先找 records，如果没有再找 list，还没有就是空数组
      const newItems = res.data.records || res.data.list || []
      
      // 注意：你的后端返回 total 是 0，这其实是后端的一个小Bug（有数据但总数为0）
      // 所以我们这里做一个兜底：如果 total 是 0 但 newItems 有数据，就暂时用数组长度当 total
      const total = res.data.total || newItems.length || 0

      results.value.push(...newItems)
      page.value++
      
      // 判断是否加载完成
      if (newItems.length === 0 || results.value.length >= total) {
        finished.value = true
      }
    } else {
      finished.value = true
    }
  } catch (error) {
    finished.value = true
  } finally {
    loading.value = false
  }
}

// 保存搜索历史
function saveHistory(keyword) {
  const history = historySearch.value.filter(h => h !== keyword)
  history.unshift(keyword)
  historySearch.value = history.slice(0, 10) // 最多保存10条
  localStorage.setItem('searchHistory', JSON.stringify(historySearch.value))
}

// 清空历史
function clearHistory() {
  historySearch.value = []
  localStorage.removeItem('searchHistory')
}

// 跳转详情
function goToDetail(taskId) {
  router.push(`/task/${taskId}`)
}

// 返回
function goBack() {
  router.back()
}

onMounted(() => {
  fetchHotSearch()
})
</script>

<style lang="scss" scoped>
.search-page {
  min-height: 100vh;
  background: $bg-color;
}

.search-header {
  display: flex;
  align-items: center;
  background: #fff;
  padding-top: env(safe-area-inset-top);
  
  .back-btn {
    padding: 12px;
    padding-left: 16px;
    display: flex;
    align-items: center;
    justify-content: center;
    color: $text-primary;
  }
  
  .van-search {
    flex: 1;
  }
}

.search-suggest {
  padding: 16px;
  
  .section-title {
    display: flex;
    align-items: center;
    justify-content: space-between;
    font-size: 14px;
    font-weight: 600;
    color: $text-primary;
    margin-bottom: 12px;
    
    .clear {
      font-size: 12px;
      font-weight: 400;
      color: $text-secondary;
    }
  }
  
  .tags {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;
    
    .tag {
      padding: 8px 16px;
      font-size: 13px;
      color: $text-secondary;
      background: #fff;
      border-radius: 16px;
    }
  }
  
  .history-search {
    margin-top: 24px;
  }
}

.search-results {
  padding-top: 8px;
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
  }
}
</style>
