<template>
  <div class="circle-page">
    <!-- Background Patterns -->
    <div class="page-backdrop"></div>
    <div class="pattern-overlay"></div>
    
    <!-- Floating Decorations -->
    <FloatingDecorations :count="10" :seed="555" />
    
    <!-- Background Text -->
    <div class="bg-text">COMMUNITY</div>

    <!-- Header -->
    <header class="circle-header">
      <div class="header-pattern"></div>
      
      <h1 class="heading-mega animate-pulse-glow">
        <span class="text-gradient">COMMUNITY</span>
      </h1>
      <p class="header-tagline">
        <span class="tagline-badge">🔍 失物</span>
        <span class="tagline-divider">·</span>
        <span class="tagline-badge">⚠️ 避雷</span>
        <span class="tagline-divider">·</span>
        <span class="tagline-badge">💡 分享</span>
      </p>
    </header>

    <!-- Tab Switch -->
    <div class="tabs-container">
      <div class="tabs-scroll">
        <button
          v-for="(tab, index) in tabs"
          :key="tab.value"
          :class="['tab-btn', { 'tab-btn--active': activeTab === tab.value }]"
          :style="{ 
            '--tab-color': tabColors[index % tabColors.length],
            transform: `rotate(${(index % 3 - 1)}deg)`
          }"
          @click="switchTab(tab.value)"
        >
          <span class="tab-icon">{{ tab.icon }}</span>
          <span class="tab-label">{{ tab.label }}</span>
        </button>
      </div>
    </div>

    <!-- Posts List -->
    <div class="posts-container">
      <!-- Empty State -->
      <div v-if="posts.length === 0 && !loading" class="empty-state">
        <span class="empty-icon animate-float">📭</span>
        <h3 class="empty-title">这里空空如也！</h3>
        <p class="empty-text">成为第一个发帖的人吧</p>
        <MaxButton @click="goCreate">
          发布第一条
        </MaxButton>
      </div>

      <!-- Loading State -->
      <div v-else-if="loading && posts.length === 0" class="loading-state">
        <span class="loading-emoji animate-bounce">✨</span>
        <span class="loading-emoji animate-bounce animate-delay-1">💫</span>
        <span class="loading-emoji animate-bounce animate-delay-2">⚡</span>
        <span class="loading-text">加载中...</span>
      </div>

      <!-- Posts Grid -->
      <div v-else class="posts-grid">
        <div
          v-for="(post, index) in posts"
          :key="post.id"
          :class="['post-card', `post-card--${cardColors[index % cardColors.length]}`]"
          :style="{ 
            transform: `rotate(${(index % 3 - 1) * 0.8}deg)`,
            animationDelay: `${index * 0.1}s`
          }"
          @click="goDetail(post.id)"
        >
          <div class="card-pattern"></div>
          
          <!-- Type Badge -->
          <div 
            class="post-badge"
            :style="{ background: getTypeBg(post.type), borderColor: getTypeBorder(post.type) }"
          >
            <span class="badge-icon">{{ getTypeIcon(post.type) }}</span>
            <span class="badge-text">{{ getTypeLabel(post.type) }}</span>
          </div>

          <!-- Header -->
          <div class="post-header">
            <MaxAvatar 
              :src="post.authorAvatar || defaultAvatar"
              :alt="post.authorName"
              size="md"
              :color="cardColors[index % cardColors.length]"
              :show-online="post.isOnline"
            />
            <div class="post-author">
              <span class="author-name">{{ post.authorName || 'MYSTERY USER' }}</span>
              <span class="post-time">{{ formatTime(post.createTime) }}</span>
            </div>
          </div>

          <!-- Content -->
          <div class="post-content">
            <h3 class="post-title ellipsis-2">{{ post.title }}</h3>
            <p class="post-text ellipsis-3">{{ post.content }}</p>
            
            <!-- Images -->
            <div v-if="post.images" class="post-images">
              <div
                v-for="(img, idx) in post.images.split(',').slice(0, 3)"
                :key="idx"
                class="post-image"
                :style="{ transform: `rotate(${idx % 2 === 0 ? '-3deg' : '3deg'})` }"
              >
                <img :src="img" alt="" />
              </div>
              <div v-if="post.images.split(',').length > 3" class="post-image-more">
                +{{ post.images.split(',').length - 3 }}
              </div>
            </div>
          </div>

          <!-- Footer -->
          <div class="post-footer">
            <div class="post-stats">
              <span class="stat-item stat-item--views">
                <span class="stat-icon">👁️</span>
                <span class="stat-value">{{ post.viewCount || 0 }}</span>
              </span>
              <span class="stat-item stat-item--likes">
                <span class="stat-icon">❤️</span>
                <span class="stat-value">{{ post.likeCount || 0 }}</span>
              </span>
              <span class="stat-item stat-item--comments">
                <span class="stat-icon">💬</span>
                <span class="stat-value">{{ post.commentCount || 0 }}</span>
              </span>
            </div>
            <MaxBadge 
              v-if="post.status === 1" 
              color="cyan" 
              size="sm"
              icon="✓"
            >
              SOLVED
            </MaxBadge>
          </div>

          <!-- Decorations -->
          <span class="card-deco card-deco--1">✨</span>
          <span class="card-deco card-deco--2">💫</span>
        </div>
      </div>

      <!-- Load More -->
      <div v-if="hasMore && !loading" class="load-more" @click="loadMore">
        <span class="load-more-text">LOAD MORE ↓</span>
      </div>

      <!-- Loading More -->
      <div v-if="loading && posts.length > 0" class="loading-more">
        <span class="loading-emoji">✨</span>
        <span class="loading-text">加载更多...</span>
      </div>

      <!-- Finished -->
      <div v-if="!hasMore && posts.length > 0" class="load-finished">
        <span>🎉</span>
        <span>已经到底啦</span>
        <span>🎉</span>
      </div>
    </div>

    <!-- FAB Button -->
    <button class="fab-button" @click="goCreate">
      <span class="fab-glow"></span>
      <span class="fab-icon">+</span>
    </button>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getPostList, POST_TYPES } from '@/api/circle'
import { MaxButton, MaxBadge, MaxAvatar, FloatingDecorations, showMaxToast } from '@/components/ui'

const router = useRouter()
const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

// Constants
const tabColors = ['#FF3AF2', '#00F5D4', '#FFE600', '#FF6B35', '#7B2FFF']
const cardColors = ['pink', 'cyan', 'yellow', 'orange', 'purple']

const tabs = [
  { value: '', label: 'ALL', icon: '🔥' },
  { value: 'LOST_FOUND', label: 'LOST', icon: '🔍' },
  { value: 'WARNING', label: 'ALERT', icon: '⚠️' },
  { value: 'EXPERIENCE', label: 'TIPS', icon: '💡' }
]

// State
const activeTab = ref('')
const posts = ref([])
const loading = ref(false)
const page = ref(1)
const total = ref(0)
const size = 10

const hasMore = computed(() => posts.value.length < total.value)

// Type helpers
const typeConfig = {
  'LOST_FOUND': { icon: '🔍', label: 'LOST', bg: '#00F5D4', border: '#0D0D1A' },
  'WARNING': { icon: '⚠️', label: 'ALERT', bg: '#FF6B35', border: '#0D0D1A' },
  'EXPERIENCE': { icon: '💡', label: 'TIPS', bg: '#7B2FFF', border: '#FFFFFF' }
}

function getTypeIcon(type) {
  return typeConfig[type]?.icon || '📝'
}

function getTypeLabel(type) {
  return typeConfig[type]?.label || POST_TYPES[type]?.label || type
}

function getTypeBg(type) {
  return typeConfig[type]?.bg || '#FF3AF2'
}

function getTypeBorder(type) {
  return typeConfig[type]?.border || '#FFFFFF'
}

function formatTime(time) {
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

// API
async function fetchPosts() {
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
    showMaxToast({ message: '加载失败', type: 'error' })
  } finally {
    loading.value = false
  }
}

function switchTab(type) {
  activeTab.value = type
  page.value = 1
  posts.value = []
  fetchPosts()
}

function loadMore() {
  if (hasMore.value && !loading.value) {
    page.value++
    fetchPosts()
  }
}

function goDetail(id) {
  router.push(`/circle/${id}`)
}

function goCreate() {
  router.push('/circle/create')
}

onMounted(() => {
  fetchPosts()
})
</script>

<style lang="scss" scoped>
.circle-page {
  min-height: 100vh;
  padding-bottom: 100px;
  position: relative;
  overflow-x: hidden;
}

// Backdrop
.page-backdrop {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background:
    radial-gradient(ellipse at 20% 20%, rgba($accent-1, 0.15) 0%, transparent 50%),
    radial-gradient(ellipse at 80% 80%, rgba($accent-2, 0.15) 0%, transparent 50%),
    radial-gradient(ellipse at 50% 50%, rgba($accent-5, 0.1) 0%, transparent 60%),
    $void;
  z-index: -2;
}

.pattern-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  @include pattern-dots($accent-1, 30px);
  opacity: 0.2;
  pointer-events: none;
  z-index: -1;
}

.bg-text {
  position: fixed;
  top: 30%;
  left: 50%;
  transform: translate(-50%, -50%) rotate(-8deg);
  font-family: $font-heading;
  font-size: 15vw;
  font-weight: 900;
  text-transform: uppercase;
  color: rgba($accent-5, 0.06);
  pointer-events: none;
  z-index: 0;
  white-space: nowrap;
}

// Header
.circle-header {
  position: relative;
  text-align: center;
  padding: $space-16 $space-4 $space-8;
  padding-top: calc($space-16 + env(safe-area-inset-top));
  z-index: 10;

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

  h1 {
    margin: 0 0 $space-6;
    position: relative;
    z-index: 1;
  }
}

.header-tagline {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: $space-3;
  margin: 0;
  position: relative;
  z-index: 1;
}

.tagline-badge {
  padding: $space-2 $space-4;
  background: rgba($void-light, 0.8);
  backdrop-filter: blur(10px);
  border: 2px solid $accent-2;
  border-radius: $radius-full;
  font-family: $font-heading;
  font-size: $text-sm;
  font-weight: 700;
  color: $accent-2;
  transform: rotate(-2deg);
}

.tagline-divider {
  color: rgba($foreground, 0.3);
  font-size: $text-2xl;
}

// Tabs
.tabs-container {
  position: sticky;
  top: 0;
  z-index: 50;
  padding: $space-4;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;

  &::-webkit-scrollbar {
    display: none;
  }
}

.tabs-scroll {
  display: flex;
  gap: $space-4;
  min-width: max-content;
  padding: $space-2;
}

.tab-btn {
  display: flex;
  align-items: center;
  gap: $space-2;
  padding: $space-4 $space-6;
  background: rgba($void-light, 0.8);
  backdrop-filter: blur(10px);
  border: $border-base solid var(--tab-color);
  border-radius: $radius-full;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 4px 4px 0 rgba($void, 0.5);

  .tab-icon {
    font-size: $text-2xl;
    transition: transform 0.3s ease;
  }

  .tab-label {
    font-family: $font-heading;
    font-size: $text-base;
    font-weight: 800;
    text-transform: uppercase;
    letter-spacing: 0.1em;
    color: $foreground;
  }

  &:hover {
    transform: translateY(-2px) rotate(0deg) !important;
    box-shadow: 6px 6px 0 rgba($void, 0.5);

    .tab-icon {
      animation: bounce-subtle 0.5s ease;
    }
  }

  &--active {
    background: $foreground;
    color: $void;
    box-shadow: 4px 4px 0 $void;

    .tab-label {
      color: $void;
    }
  }
}

// Posts Container
.posts-container {
  padding: 0 $space-4;
  max-width: 1280px;
  margin: 0 auto;
}

// Empty State
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: $space-16 $space-6;
  background: rgba($void-light, 0.5);
  backdrop-filter: blur(10px);
  border: $border-base dashed $accent-5;
  border-radius: $radius-3xl;
  text-align: center;

  .empty-icon {
    font-size: 100px;
    margin-bottom: $space-6;
  }

  .empty-title {
    font-family: $font-heading;
    font-size: $text-2xl;
    font-weight: 800;
    color: $foreground;
    @include text-shadow('md');
    margin: 0 0 $space-2;
  }

  .empty-text {
    color: rgba($foreground, 0.6);
    margin-bottom: $space-6;
  }
}

// Loading State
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

// Posts Grid
.posts-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: $space-8;
  padding: $space-4 0;

  @media (min-width: 768px) {
    gap: $space-12;
  }
}

// Post Card
.post-card {
  position: relative;
  background: rgba($void-light, 0.9);
  backdrop-filter: blur(12px);
  border: $border-base solid;
  border-radius: $radius-3xl;
  padding: $space-6;
  cursor: pointer;
  transition: all 0.3s ease;
  animation: slideUp 0.5s ease forwards;
  opacity: 0;
  overflow: hidden;

  &:nth-child(odd) {
    @media (min-width: 768px) {
      margin-top: $space-12;
    }
  }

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

    &--1 { top: -10px; right: 30px; font-size: 20px; }
    &--2 { bottom: -10px; left: 20px; font-size: 16px; }
  }

  &:hover {
    transform: scale(1.02) rotate(0deg) !important;

    .card-deco { opacity: 1; }
  }

  // Color variants
  &--pink { border-color: $accent-1; box-shadow: 6px 6px 0 $accent-3, 12px 12px 0 $accent-5; }
  &--cyan { border-color: $accent-2; box-shadow: 6px 6px 0 $accent-4, 12px 12px 0 $accent-1; }
  &--yellow { border-color: $accent-3; box-shadow: 6px 6px 0 $accent-1, 12px 12px 0 $accent-5; }
  &--orange { border-color: $accent-4; box-shadow: 6px 6px 0 $accent-2, 12px 12px 0 $accent-5; }
  &--purple { border-color: $accent-5; box-shadow: 6px 6px 0 $accent-1, 12px 12px 0 $accent-2; }
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(20px); }
  to { opacity: 1; transform: translateY(0); }
}

.post-badge {
  position: absolute;
  top: -$space-3;
  right: -$space-3;
  display: flex;
  align-items: center;
  gap: $space-1;
  padding: $space-2 $space-3;
  border: 3px solid;
  border-radius: $radius-lg;
  font-family: $font-heading;
  font-size: $text-xs;
  font-weight: 800;
  text-transform: uppercase;
  transform: rotate(5deg);
  z-index: 10;

  .badge-icon { font-size: $text-sm; }
  .badge-text { color: $void; }
}

.post-header {
  display: flex;
  align-items: center;
  gap: $space-4;
  padding-bottom: $space-4;
  margin-bottom: $space-4;
  border-bottom: 3px dashed rgba($foreground, 0.1);
  position: relative;
  z-index: 1;
}

.post-author {
  display: flex;
  flex-direction: column;

  .author-name {
    font-family: $font-heading;
    font-size: $text-base;
    font-weight: 700;
    color: $foreground;
  }

  .post-time {
    font-size: $text-xs;
    color: rgba($foreground, 0.5);
    text-transform: uppercase;
    letter-spacing: 0.05em;
  }
}

.post-content {
  position: relative;
  z-index: 1;
  margin-bottom: $space-4;
}

.post-title {
  font-family: $font-heading;
  font-size: $text-xl;
  font-weight: 800;
  color: $foreground;
  text-transform: uppercase;
  margin: 0 0 $space-2;
  @include text-shadow('xs');
}

.post-text {
  font-size: $text-base;
  color: rgba($foreground, 0.8);
  line-height: 1.6;
  margin: 0;
}

.post-images {
  display: flex;
  gap: $space-2;
  margin-top: $space-4;
}

.post-image {
  width: 60px;
  height: 60px;
  border-radius: $radius-lg;
  border: 2px solid rgba($foreground, 0.2);
  overflow: hidden;
  transition: transform 0.2s ease;

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  &:hover {
    transform: scale(1.1) rotate(0deg) !important;
    z-index: 10;
  }
}

.post-image-more {
  width: 60px;
  height: 60px;
  border-radius: $radius-lg;
  border: 2px solid $accent-5;
  background: rgba($accent-5, 0.2);
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: $font-heading;
  font-weight: 800;
  color: $accent-5;
}

.post-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: $space-4;
  position: relative;
  z-index: 1;
}

.post-stats {
  display: flex;
  gap: $space-4;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: $space-1;
  font-size: $text-sm;
  font-weight: 600;

  .stat-icon { font-size: $text-base; }
  .stat-value { color: rgba($foreground, 0.6); }

  &--views .stat-value { color: $accent-2; }
  &--likes .stat-value { color: $accent-1; }
  &--comments .stat-value { color: $accent-5; }
}

// Load More
.load-more {
  text-align: center;
  padding: $space-8;
  cursor: pointer;

  .load-more-text {
    display: inline-block;
    padding: $space-3 $space-6;
    background: transparent;
    border: 2px solid rgba($foreground, 0.2);
    border-radius: $radius-full;
    font-family: $font-heading;
    font-size: $text-sm;
    font-weight: 700;
    color: rgba($foreground, 0.6);
    transition: all 0.2s ease;

    &:hover {
      border-color: $accent-1;
      color: $accent-1;
      background: rgba($accent-1, 0.1);
    }
  }
}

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

// FAB Button
.fab-button {
  position: fixed;
  right: $space-6;
  bottom: 100px;
  width: 72px;
  height: 72px;
  background: $gradient-neon;
  background-size: 200% auto;
  border: $border-base solid $accent-3;
  border-radius: 50%;
  cursor: pointer;
  z-index: 100;
  transition: all 0.3s ease;
  box-shadow: $shadow-hard-sm, $glow-multi;
  animation: pulse-glow 3s ease-in-out infinite;

  .fab-glow {
    position: absolute;
    top: -10px;
    left: -10px;
    right: -10px;
    bottom: -10px;
    background: $gradient-neon;
    border-radius: 50%;
    opacity: 0.4;
    filter: blur(15px);
    z-index: -1;
  }

  .fab-icon {
    font-size: 36px;
    font-weight: 300;
    color: $foreground;
  }

  &:hover {
    transform: scale(1.1);
    box-shadow: $shadow-hard-lg, $glow-lg;
  }

  &:active {
    transform: scale(0.95);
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
