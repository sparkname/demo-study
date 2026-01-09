<template>
  <div class="circle-page min-h-screen bg-void relative overflow-hidden font-body selection:bg-neon-pink selection:text-white">
    <!-- JIT Safelist: 
      border-neon-pink border-neon-cyan border-neon-yellow border-neon-orange border-neon-purple
      bg-neon-pink bg-neon-cyan bg-neon-yellow bg-neon-orange bg-neon-purple
      text-neon-pink text-neon-cyan text-neon-yellow text-neon-orange text-neon-purple
    -->

    <!-- 背景图案 Global Patterns -->
    <div class="fixed inset-0 pointer-events-none z-0 opacity-20" :style="bgPattern"></div>
    <div class="fixed inset-0 pointer-events-none z-0 opacity-10 bg-[radial-gradient(circle_at_50%_50%,rgba(123,47,255,0.2),transparent_70%)]"></div>

    <!-- 漂浮装饰 Floating Decorations -->
    <div class="fixed top-20 left-10 text-6xl animate-float opacity-80 z-0 pointer-events-none">✨</div>
    <div class="fixed top-40 right-10 text-5xl animate-wiggle opacity-80 z-0 pointer-events-none">🚀</div>
    <div class="fixed bottom-32 left-8 text-7xl animate-spin-slow opacity-60 z-0 pointer-events-none">🌀</div>
    <div class="fixed bottom-40 right-12 text-6xl animate-float-reverse opacity-70 z-0 pointer-events-none">👾</div>

    <!-- 头部 -->
    <div class="relative z-10 pt-20 pb-12 px-6 text-center">
      <h1 class="font-display text-7xl md:text-8xl text-white tracking-wider mb-4 animate-pulse-glow"
          style="text-shadow: 4px 4px 0px #7B2FFF, 8px 8px 0px #FF3AF2;">
        COMMUNITY
      </h1>
      <p class="font-heading text-xl md:text-2xl text-neon-cyan font-bold tracking-widest uppercase bg-void-light/50 inline-block px-4 py-2 rounded-full border-2 border-neon-cyan backdrop-blur-sm -rotate-2">
        失物 · 避雷 · 分享
      </p>
    </div>

    <!-- Tab 切换 -->
    <div class="relative z-20 px-4 mb-12 overflow-x-auto no-scrollbar">
      <div class="flex gap-4 min-w-max px-2 pb-4">
        <div 
          v-for="(tab, index) in tabs" 
          :key="tab.value"
          class="group relative px-8 py-4 rounded-full border-4 cursor-pointer transition-all duration-300 transform hover:-translate-y-1 active:translate-y-0"
          :class="[
            activeTab === tab.value 
              ? `bg-white text-void border-${getAccentColor(index)} shadow-[4px_4px_0_#000]` 
              : `bg-void-light/80 text-white border-${getAccentColor(index)} hover:bg-white/10`
          ]"
          @click="switchTab(tab.value)"
        >
          <div class="flex items-center gap-3 font-heading font-black text-lg uppercase tracking-wider">
            <span class="text-2xl group-hover:animate-bounce">{{ tab.icon }}</span>
            <span>{{ tab.label }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 帖子列表 -->
    <div class="relative z-10 px-4 md:px-8 pb-32 max-w-7xl mx-auto" v-loading="loading">
      
      <!-- Empty State -->
      <div v-if="posts.length === 0 && !loading" class="text-center py-20 bg-void-light/30 rounded-3xl border-4 border-dashed border-neon-purple backdrop-blur-md">
        <div class="text-9xl mb-6 animate-float">📭</div>
        <p class="text-2xl font-heading text-white mb-8">这里空空如也！</p>
        <van-button 
          class="!border-4 !border-neon-yellow !bg-neon-pink !text-white !font-black !px-8 !h-14 !rounded-full !text-xl shadow-hard-2 hover:scale-105 transition-transform"
          @click="goCreate"
        >
          发布第一条 / POST NOW
        </van-button>
      </div>

      <!-- Grid Layout -->
      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-8 md:gap-12">
        <div 
          v-for="(post, index) in posts" 
          :key="post.id" 
          class="relative group"
          :class="{ 'md:translate-y-12': index % 2 === 1 }"
          @click="goDetail(post.id)"
        >
          <!-- Card Container -->
          <div 
            class="h-full bg-void-light/90 backdrop-blur-md border-4 rounded-[2rem] p-6 transition-all duration-300 hover:scale-[1.02] hover:-rotate-1 z-10 relative flex flex-col"
            :class="[
              `border-${getAccentColor(index)}`,
              index % 2 === 0 ? 'shadow-hard-2' : 'shadow-hard-3'
            ]"
          >
            <!-- Badge -->
            <div 
              class="absolute -top-4 -right-4 px-4 py-2 rounded-xl border-4 font-black text-sm uppercase transform rotate-3 shadow-sm z-20"
              :class="getTypeStyle(post.type)"
            >
              {{ getTypeLabel(post.type) }}
            </div>

            <!-- Header -->
            <div class="flex items-center gap-4 mb-6 pb-4 border-b-4 border-dashed border-white/10">
              <div class="relative">
                <van-image 
                  :src="post.authorAvatar || defaultAvatar" 
                  class="w-14 h-14 rounded-full border-2 border-white"
                  fit="cover"
                />
                <div class="absolute -bottom-1 -right-1 w-5 h-5 bg-neon-green rounded-full border-2 border-void"></div>
              </div>
              <div>
                <div class="font-heading font-bold text-white text-lg leading-tight">{{ post.authorName || 'MYSTERY USER' }}</div>
                <div class="font-mono text-xs text-white/60 mt-1">{{ formatTime(post.createTime) }}</div>
              </div>
            </div>

            <!-- Content -->
            <div class="flex-1 mb-6">
              <h3 class="font-heading font-black text-2xl text-white mb-3 leading-tight line-clamp-2" style="text-shadow: 2px 2px 0px rgba(0,0,0,0.5)">
                {{ post.title }}
              </h3>
              <p class="font-body text-white/80 text-lg leading-relaxed line-clamp-3 mb-4">
                {{ truncate(post.content, 80) }}
              </p>
              
              <!-- Images -->
              <div class="flex gap-2 mb-4 overflow-hidden" v-if="post.images">
                <div 
                  v-for="(img, idx) in post.images.split(',').slice(0, 3)" 
                  :key="idx"
                  class="relative w-16 h-16 rounded-xl border-2 border-white/20 overflow-hidden transform hover:scale-110 transition-transform cursor-zoom-in"
                  :style="{ transform: `rotate(${idx % 2 === 0 ? '-3deg' : '3deg'})` }"
                >
                  <van-image :src="img" width="100%" height="100%" fit="cover" />
                </div>
              </div>
            </div>

            <!-- Footer -->
            <div class="mt-auto pt-4 flex items-center justify-between text-sm font-bold text-white/60 group-hover:text-white transition-colors">
              <div class="flex gap-4">
                <span class="flex items-center gap-1"><van-icon name="eye" class="text-neon-cyan" /> {{ post.viewCount || 0 }}</span>
                <span class="flex items-center gap-1"><van-icon name="like" class="text-neon-pink" /> {{ post.likeCount || 0 }}</span>
              </div>
              <div v-if="post.status === 1" class="text-neon-cyan font-black flex items-center gap-1">
                <van-icon name="checked" /> SOLVED
              </div>
            </div>
          </div>
          
          <!-- Decorative Background Element behind card -->
          <div 
            class="absolute inset-0 rounded-[2rem] opacity-0 group-hover:opacity-100 transition-opacity duration-300 pointer-events-none -z-10 blur-xl"
            :class="`bg-${getAccentColor(index)}`"
          ></div>
        </div>
      </div>
    </div>

    <!-- 悬浮按钮 FAB -->
    <div 
      class="fixed right-6 bottom-28 z-50 group cursor-pointer"
      @click="goCreate"
    >
      <div class="absolute inset-0 bg-neon-pink rounded-full blur-lg opacity-50 group-hover:opacity-100 animate-pulse-glow transition-opacity"></div>
      <div class="relative w-20 h-20 bg-gradient-to-br from-neon-pink via-neon-purple to-neon-cyan rounded-full border-4 border-neon-yellow flex items-center justify-center shadow-hard-3 transition-transform group-hover:scale-110 group-active:scale-95">
        <van-icon name="plus" class="text-3xl text-white font-black drop-shadow-md" />
      </div>
    </div>

    <!-- Load More -->
    <div class="py-12 text-center relative z-10" v-if="hasMore && !loading" @click="loadMore">
      <span class="inline-block px-8 py-3 rounded-full border-2 border-white/20 text-white/60 font-heading font-bold cursor-pointer hover:bg-white/10 hover:border-white transition-all">
        LOAD MORE ↓
      </span>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { getPostList, POST_TYPES } from '@/api/circle'
import { showToast } from 'vant'

const router = useRouter()
const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

const tabs = [
  { value: '', label: 'ALL', icon: '🔥' },
  { value: 'LOST_FOUND', label: 'LOST', icon: '🔍' },
  { value: 'WARNING', label: 'ALERT', icon: '⚠️' },
  { value: 'EXPERIENCE', label: 'TIPS', icon: '💡' }
]

const activeTab = ref('')
const posts = ref([])
const loading = ref(false)
const page = ref(1)
const total = ref(0)
const size = 10

const hasMore = computed(() => posts.value.length < total.value)

// Design System Helpers
const accents = ['neon-pink', 'neon-cyan', 'neon-yellow', 'neon-orange', 'neon-purple']

const getAccentColor = (index) => {
  return accents[index % accents.length]
}

const getTypeStyle = (type) => {
  const styles = {
    'LOST_FOUND': 'bg-neon-cyan text-void border-void',
    'WARNING': 'bg-neon-orange text-void border-void',
    'EXPERIENCE': 'bg-neon-purple text-white border-white',
    // Default fallback
    'default': 'bg-neon-pink text-white border-white'
  }
  return styles[type] || styles['default']
}

const bgPattern = {
  backgroundImage: `radial-gradient(circle, #FF3AF2 1px, transparent 1px)`,
  backgroundSize: '30px 30px'
}

const switchTab = (type) => {
  activeTab.value = type
  page.value = 1
  posts.value = []
  fetchPosts()
}

const fetchPosts = async () => {
  loading.value = true
  try {
    const res = await getPostList({
      page: page.value,
      size,
      type: activeTab.value || undefined
    })
    if (res.success) {
      if (page.value === 1) {
        posts.value = res.list
      } else {
        posts.value.push(...res.list)
      }
      total.value = res.total
    }
  } catch (e) {
    showToast('加载失败')
  } finally {
    loading.value = false
  }
}

const loadMore = () => {
  if (hasMore.value) {
    page.value++
    fetchPosts()
  }
}

const goDetail = (id) => {
  router.push(`/circle/${id}`)
}

const goCreate = () => {
  router.push('/circle/create')
}

const getTypeLabel = (type) => {
  return POST_TYPES[type]?.label || type
}

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now - date
  if (diff < 60000) return 'JUST NOW'
  if (diff < 3600000) return Math.floor(diff / 60000) + ' MIN AGO'
  if (diff < 86400000) return Math.floor(diff / 3600000) + ' HRS AGO'
  if (diff < 604800000) return Math.floor(diff / 86400000) + ' DAYS AGO'
  return date.toLocaleDateString()
}

const truncate = (text, length) => {
  if (!text) return ''
  return text.length > length ? text.slice(0, length) + '...' : text
}

onMounted(() => {
  fetchPosts()
})
</script>

<style scoped>
/* Custom Scrollbar hide */
.no-scrollbar::-webkit-scrollbar {
  display: none;
}
.no-scrollbar {
  -ms-overflow-style: none;
  scrollbar-width: none;
}
</style>
