<template>
  <div class="profile-page">
    <!-- Floating Decorations -->
    <FloatingDecorations :count="8" :seed="456" />
    
    <!-- Large Title Header -->
    <header class="profile-header">
      <div class="header-pattern"></div>
      <h1 class="heading-xl">
        <span class="text-gradient">我的</span>
        <span class="title-emoji animate-wiggle">👤</span>
      </h1>
    </header>

    <!-- User Card -->
    <section class="user-section">
      <!-- Logged In State -->
      <div v-if="isLoggedIn" class="user-card" @click="goToSettings">
        <div class="card-pattern"></div>
        
        <!-- Avatar -->
        <div class="avatar-container" @click.stop="handleAvatarClick">
          <MaxAvatar 
            :src="userInfo.avatar || defaultAvatar" 
            :alt="userInfo.nickname"
            size="xl"
            color="pink"
          />
          <span class="avatar-edit">📷</span>
        </div>
        
        <!-- User Info -->
        <div class="user-info">
          <h2 class="user-name">{{ userInfo.nickname }}</h2>
          <button class="credit-badge" @click.stop="goToCredit">
            <span class="credit-icon">💎</span>
            <span class="credit-text">信誉分 {{ userInfo.reputationScore || userInfo.creditScore || 100 }}</span>
            <span class="credit-arrow">→</span>
          </button>
        </div>
        
        <!-- Arrow -->
        <span class="card-arrow">→</span>
        
        <!-- Decorations -->
        <span class="card-deco card-deco--1">✨</span>
        <span class="card-deco card-deco--2">💫</span>
      </div>

      <!-- Not Logged In State -->
      <div v-else class="user-card user-card--guest" @click="goToLogin">
        <div class="card-pattern"></div>
        
        <div class="avatar-container">
          <div class="avatar-placeholder">
            <span>👤</span>
          </div>
        </div>
        
        <div class="user-info">
          <h2 class="user-name">点击登录</h2>
          <p class="user-hint">登录体验更多功能</p>
        </div>
        
        <span class="card-arrow">→</span>
      </div>
    </section>

    <!-- Stats Grid -->
    <section v-if="isLoggedIn" class="stats-section">
      <div 
        v-for="(stat, index) in statsData" 
        :key="stat.key"
        :class="['stat-card', `stat-card--${cardColors[index % cardColors.length]}`]"
        :style="{ transform: `rotate(${(index % 3 - 1)}deg)` }"
        @click="stat.action && stat.action()"
      >
        <span class="stat-icon">{{ stat.icon }}</span>
        <span class="stat-value">{{ stat.value }}</span>
        <span class="stat-label">{{ stat.label }}</span>
      </div>
    </section>

    <!-- Menu Sections -->
    <section class="menu-section">
      <!-- Main Menu -->
      <div class="menu-group">
        <div 
          v-for="(item, index) in mainMenuItems" 
          :key="item.path"
          :class="['menu-item', `menu-item--${cardColors[index % cardColors.length]}`]"
          @click="navigateTo(item.path)"
        >
          <div class="menu-icon-wrapper" :style="{ background: item.iconBg }">
            <span class="menu-icon">{{ item.icon }}</span>
          </div>
          <div class="menu-content">
            <span class="menu-title">{{ item.title }}</span>
            <span v-if="item.subtitle" class="menu-subtitle">{{ item.subtitle }}</span>
          </div>
          <div class="menu-right">
            <span v-if="item.badge" class="menu-badge">{{ item.badge }}</span>
            <span v-if="item.value" :class="['menu-value', item.valueClass]">{{ item.value }}</span>
            <span class="menu-arrow">→</span>
          </div>
        </div>
      </div>

      <!-- New Features -->
      <div class="menu-group">
        <h3 class="group-title">
          <span class="title-text">🆕 新功能</span>
          <span class="title-line"></span>
        </h3>
        <div 
          v-for="(item, index) in newFeatureItems" 
          :key="item.path"
          :class="['menu-item', 'menu-item--featured', `menu-item--${cardColors[(index + 2) % cardColors.length]}`]"
          @click="navigateTo(item.path)"
        >
          <div class="menu-icon-wrapper" :style="{ background: item.iconBg }">
            <span class="menu-icon">{{ item.icon }}</span>
          </div>
          <div class="menu-content">
            <span class="menu-title">{{ item.title }}</span>
            <span v-if="item.subtitle" class="menu-subtitle">{{ item.subtitle }}</span>
          </div>
          <span class="menu-arrow">→</span>
        </div>
      </div>

      <!-- Support Menu -->
      <div class="menu-group">
        <h3 class="group-title">
          <span class="title-text">🛠️ 支持</span>
          <span class="title-line"></span>
        </h3>
        <div 
          v-for="item in supportMenuItems" 
          :key="item.path"
          class="menu-item menu-item--subtle"
          @click="navigateTo(item.path)"
        >
          <div class="menu-icon-wrapper menu-icon-wrapper--gray">
            <span class="menu-icon">{{ item.icon }}</span>
          </div>
          <span class="menu-title">{{ item.title }}</span>
          <span class="menu-arrow">→</span>
        </div>
      </div>
    </section>

    <!-- Logout Button -->
    <section v-if="isLoggedIn" class="logout-section">
      <MaxButton 
        variant="outline" 
        color="pink" 
        block
        @click="handleLogout"
      >
        退出登录
      </MaxButton>
    </section>

    <!-- Version -->
    <footer class="version-footer">
      <span class="version-text">Uni-Bounty</span>
      <span class="version-emoji">🚀</span>
      <span class="version-number">v1.0.0</span>
    </footer>

    <!-- Avatar Action Sheet -->
    <MaxPopup v-model="showAvatarSheet" title="更换头像" position="bottom">
      <div class="avatar-actions">
        <button class="avatar-action" @click="onSelectAction('camera')">
          <span class="action-icon">📷</span>
          <span class="action-text">拍照</span>
        </button>
        <button class="avatar-action" @click="onSelectAction('album')">
          <span class="action-icon">🖼️</span>
          <span class="action-text">从相册选择</span>
        </button>
      </div>
    </MaxPopup>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { userApi } from '@/api/user'
import { taskApi } from '@/api/task'
import { uploadApi } from '@/api/upload'
import { DEFAULT_AVATAR } from '@/utils/constants'
import { MaxButton, MaxAvatar, MaxPopup, FloatingDecorations, showMaxToast, showMaxConfirm } from '@/components/ui'

const router = useRouter()
const userStore = useUserStore()

// Constants
const defaultAvatar = DEFAULT_AVATAR
const cardColors = ['pink', 'cyan', 'yellow', 'orange', 'purple']

// State
const showAvatarSheet = ref(false)
const taskStats = ref({
  publishCount: 0,
  receiveCount: 0,
  completeRate: 0
})

// Computed
const isLoggedIn = computed(() => userStore.isLoggedIn)
const userInfo = computed(() => userStore.userInfo)
const unreadCount = computed(() => userStore.unreadCount)

// Stats Data
const statsData = computed(() => [
  { 
    key: 'balance',
    icon: '💰', 
    value: `¥${(userInfo.value.balance || 0).toFixed(2)}`, 
    label: '余额',
    action: () => navigateTo('/wallet')
  },
  { 
    key: 'published',
    icon: '📤', 
    value: taskStats.value.publishCount || 0, 
    label: '发布',
    action: () => navigateTo('/orders', { type: 'PUBLISHED' })
  },
  { 
    key: 'received',
    icon: '📥', 
    value: taskStats.value.receiveCount || 0, 
    label: '接单',
    action: () => navigateTo('/orders', { type: 'RECEIVED' })
  },
  { 
    key: 'rate',
    icon: '⭐', 
    value: `${taskStats.value.completeRate || 0}%`, 
    label: '好评率'
  }
])

// Menu Items
const mainMenuItems = computed(() => [
  { 
    path: '/wallet', 
    title: '我的钱包', 
    icon: '💰',
    iconBg: 'linear-gradient(135deg, #FF3AF2, #7B2FFF)'
  },
  { 
    path: '/messages', 
    title: '消息通知', 
    icon: '🔔',
    iconBg: 'linear-gradient(135deg, #FF6B35, #FF3AF2)',
    badge: unreadCount.value > 0 ? unreadCount.value : null
  },
  { 
    path: '/address', 
    title: '地址管理', 
    icon: '📍',
    iconBg: 'linear-gradient(135deg, #00F5D4, #7B2FFF)'
  },
  { 
    path: '/verification', 
    title: '实名认证', 
    icon: '🪪',
    iconBg: 'linear-gradient(135deg, #FFE600, #FF6B35)',
    value: userInfo.value.isVerified ? '已认证' : '未认证',
    valueClass: userInfo.value.isVerified ? 'value--success' : 'value--pending'
  },
  { 
    path: '/invite', 
    title: '邀请有礼', 
    icon: '🎁',
    iconBg: 'linear-gradient(135deg, #FF3AF2, #FF6B35)',
    value: '得 ¥5.00',
    valueClass: 'value--promo'
  }
])

const newFeatureItems = [
  { 
    path: '/ai-chat', 
    title: 'AI 智能客服', 
    subtitle: '7×24 小时智能问答',
    icon: '🤖',
    iconBg: 'linear-gradient(135deg, #7B2FFF, #FF3AF2)'
  },
  { 
    path: '/dashboard', 
    title: '数据大屏', 
    subtitle: '平台运营数据概览',
    icon: '📊',
    iconBg: 'linear-gradient(135deg, #00F5D4, #7B2FFF)'
  }
]

const supportMenuItems = [
  { path: '/help', title: '帮助中心', icon: '❓' },
  { path: '/feedback', title: '意见反馈', icon: '💬' },
  { path: '/about', title: '关于我们', icon: 'ℹ️' }
]

// Methods
function navigateTo(path, query = {}) {
  router.push({ path, query })
}

function goToLogin() {
  router.push('/login')
}

function goToSettings() {
  // Can navigate to settings page
}

function goToCredit() {
  router.push('/credit')
}

function handleAvatarClick() {
  showAvatarSheet.value = true
}

async function onSelectAction(action) {
  showAvatarSheet.value = false
  
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/*'
  
  if (action === 'camera') {
    input.capture = 'environment'
  }
  
  input.onchange = async (e) => {
    const file = e.target.files[0]
    if (file) {
      await uploadAvatar(file)
    }
  }
  
  input.click()
}

async function uploadAvatar(file) {
  if (file.size > 2 * 1024 * 1024) {
    showMaxToast({ message: '图片大小不能超过2MB', type: 'error' })
    return
  }
  
  showMaxToast({ message: '上传中...', type: 'loading', duration: 0 })
  
  try {
    const uploadRes = await uploadApi.uploadImage(file, 'AVATAR')
    
    let imageUrl = null
    if (uploadRes && uploadRes.code === 200 && uploadRes.data) {
      imageUrl = uploadRes.data.url || uploadRes.data.imageUrl || uploadRes.data.path ||
                 (typeof uploadRes.data === 'string' ? uploadRes.data : null)
    }
    
    if (!imageUrl) {
      showMaxToast({ message: '图片上传失败', type: 'error' })
      return
    }
    
    const updateRes = await userApi.updateAvatar(imageUrl)
    const isSuccess = updateRes && (updateRes.code === 200 || updateRes.code === 0)
    
    if (isSuccess) {
      userStore.updateUserInfo({ avatar: imageUrl })
      try {
        await userStore.fetchUserInfo()
      } catch (e) {}
      showMaxToast({ message: '头像更新成功', type: 'success' })
    } else {
      showMaxToast({ message: updateRes?.message || '头像更新失败', type: 'error' })
    }
  } catch (error) {
    showMaxToast({ message: '上传失败，请重试', type: 'error' })
  }
}

async function handleLogout() {
  const confirmed = await showMaxConfirm({
    title: '确认退出',
    message: '确定要退出登录吗？'
  })
  
  if (confirmed) {
    userStore.logout()
    router.replace('/')
  }
}

async function loadTaskStats() {
  if (!userStore.isLoggedIn) return
  
  try {
    const res = await taskApi.getUserStats()
    if (res.code === 200 && res.data) {
      taskStats.value = res.data
    }
  } catch (error) {
    // Ignore
  }
}

onMounted(() => {
  loadTaskStats()
})
</script>

<style lang="scss" scoped>
.profile-page {
  min-height: 100vh;
  padding-bottom: 100px;
  position: relative;
}

// Header
.profile-header {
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
    font-size: $text-4xl;
  }
}

// User Section
.user-section {
  padding: 0 $space-4;
  margin-bottom: $space-6;
}

.user-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: $space-5;
  padding: $space-6;
  background: rgba($void-light, 0.8);
  backdrop-filter: blur(12px);
  border: $border-base solid $accent-1;
  border-radius: $radius-3xl;
  box-shadow: 6px 6px 0 $accent-3, 12px 12px 0 $accent-5;
  cursor: pointer;
  transition: all 0.3s ease;
  overflow: hidden;

  .card-pattern {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    @include pattern-dots($accent-2, 20px);
    opacity: 0.1;
    pointer-events: none;
  }

  .card-deco {
    position: absolute;
    opacity: 0;
    transition: all 0.3s ease;
    pointer-events: none;

    &--1 { top: -8px; right: 20px; font-size: 20px; }
    &--2 { bottom: -8px; left: 20px; font-size: 16px; }
  }

  &:hover {
    transform: translateY(-4px) scale(1.01);
    box-shadow: 10px 10px 0 $accent-3, 20px 20px 0 $accent-5, 30px 30px 0 $accent-1;

    .card-deco { opacity: 1; }
  }

  &--guest {
    border-color: $accent-5;
    box-shadow: 6px 6px 0 $accent-1, 12px 12px 0 $accent-2;
  }
}

.avatar-container {
  position: relative;
  z-index: 1;

  .avatar-edit {
    position: absolute;
    bottom: -4px;
    right: -4px;
    width: 28px;
    height: 28px;
    background: $accent-1;
    border: 2px solid $void;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 14px;
    opacity: 0;
    transition: opacity 0.2s ease;
  }

  &:hover .avatar-edit {
    opacity: 1;
  }
}

.avatar-placeholder {
  width: 96px;
  height: 96px;
  background: rgba($void, 0.5);
  border: 3px solid $accent-5;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40px;
}

.user-info {
  flex: 1;
  position: relative;
  z-index: 1;

  .user-name {
    font-family: $font-heading;
    font-size: $text-2xl;
    font-weight: 800;
    color: $foreground;
    margin: 0 0 $space-2;
    @include text-shadow('sm');
  }

  .user-hint {
    font-size: $text-sm;
    color: rgba($foreground, 0.6);
    margin: 0;
  }
}

.credit-badge {
  display: inline-flex;
  align-items: center;
  gap: $space-2;
  padding: $space-2 $space-3;
  background: rgba($accent-2, 0.15);
  border: 2px solid $accent-2;
  border-radius: $radius-full;
  cursor: pointer;
  transition: all 0.2s ease;

  .credit-icon { font-size: $text-lg; }
  .credit-text { 
    font-family: $font-heading;
    font-size: $text-sm; 
    font-weight: 700;
    color: $accent-2; 
  }
  .credit-arrow { color: $accent-2; }

  &:hover {
    background: $accent-2;
    .credit-text, .credit-arrow { color: $void; }
  }
}

.card-arrow {
  position: relative;
  z-index: 1;
  font-size: $text-xl;
  color: rgba($foreground, 0.5);
  transition: transform 0.2s ease;
}

.user-card:hover .card-arrow {
  transform: translateX(4px);
  color: $accent-1;
}

// Stats Section
.stats-section {
  position: relative;
  z-index: 10;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: $space-3;
  padding: 0 $space-4;
  margin-bottom: $space-8;
}

.stat-card {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: $space-4 $space-2;
  background: rgba($void-light, 0.8);
  border: 3px solid;
  border-radius: $radius-xl;
  cursor: pointer;
  transition: all 0.3s ease;

  &--pink { border-color: $accent-1; }
  &--cyan { border-color: $accent-2; }
  &--yellow { border-color: $accent-3; }
  &--orange { border-color: $accent-4; }
  &--purple { border-color: $accent-5; }

  &:hover {
    transform: translateY(-4px) scale(1.05) !important;
  }

  .stat-icon {
    font-size: $text-2xl;
    margin-bottom: $space-2;
  }

  .stat-value {
    font-family: $font-heading;
    font-size: $text-lg;
    font-weight: 800;
    color: $foreground;
  }

  .stat-label {
    font-size: $text-xs;
    font-weight: 700;
    text-transform: uppercase;
    letter-spacing: 0.05em;
    color: rgba($foreground, 0.6);
    margin-top: $space-1;
  }
}

// Menu Section
.menu-section {
  position: relative;
  z-index: 10;
  padding: 0 $space-4;
}

.menu-group {
  margin-bottom: $space-6;
}

.group-title {
  display: flex;
  align-items: center;
  gap: $space-3;
  margin-bottom: $space-4;

  .title-text {
    font-family: $font-heading;
    font-size: $text-sm;
    font-weight: 800;
    text-transform: uppercase;
    letter-spacing: 0.1em;
    color: $accent-2;
    white-space: nowrap;
  }

  .title-line {
    flex: 1;
    height: 2px;
    background: linear-gradient(90deg, $accent-2, transparent);
  }
}

.menu-item {
  display: flex;
  align-items: center;
  gap: $space-4;
  padding: $space-4;
  margin-bottom: $space-3;
  background: rgba($void-light, 0.6);
  border: 3px solid transparent;
  border-radius: $radius-xl;
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    border-color: $accent-1;
    transform: translateX(4px);
  }

  &--pink:hover { border-color: $accent-1; }
  &--cyan:hover { border-color: $accent-2; }
  &--yellow:hover { border-color: $accent-3; }
  &--orange:hover { border-color: $accent-4; }
  &--purple:hover { border-color: $accent-5; }

  &--featured {
    background: rgba($void-light, 0.8);
    border: 3px dashed $accent-5;

    &:hover {
      border-style: solid;
    }
  }

  &--subtle {
    background: transparent;
    padding: $space-3 $space-4;

    &:hover {
      background: rgba($void-light, 0.4);
    }
  }
}

.menu-icon-wrapper {
  width: 40px;
  height: 40px;
  border-radius: $radius-lg;
  display: flex;
  align-items: center;
  justify-content: center;

  &--gray {
    background: rgba($foreground, 0.1) !important;
  }
}

.menu-icon {
  font-size: $text-xl;
}

.menu-content {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.menu-title {
  font-family: $font-heading;
  font-size: $text-base;
  font-weight: 700;
  color: $foreground;
}

.menu-subtitle {
  font-size: $text-xs;
  color: rgba($foreground, 0.5);
  margin-top: 2px;
}

.menu-right {
  display: flex;
  align-items: center;
  gap: $space-2;
}

.menu-badge {
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  background: $accent-1;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 800;
  color: $foreground;
  display: flex;
  align-items: center;
  justify-content: center;
}

.menu-value {
  font-size: $text-sm;
  font-weight: 600;

  &--success { color: $accent-2; }
  &--pending { color: rgba($foreground, 0.5); }
  &--promo { color: $accent-1; font-weight: 700; }
}

.menu-arrow {
  font-size: $text-lg;
  color: rgba($foreground, 0.4);
  transition: transform 0.2s ease;
}

.menu-item:hover .menu-arrow {
  transform: translateX(4px);
  color: $accent-1;
}

// Logout Section
.logout-section {
  padding: 0 $space-4;
  margin-top: $space-8;
}

// Version Footer
.version-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-2;
  padding: $space-8 $space-4;
  
  .version-text {
    font-family: $font-heading;
    font-size: $text-sm;
    font-weight: 700;
    color: rgba($foreground, 0.3);
  }

  .version-emoji {
    font-size: $text-base;
    animation: float 3s ease-in-out infinite;
  }

  .version-number {
    font-size: $text-xs;
    color: rgba($foreground, 0.2);
  }
}

// Avatar Actions
.avatar-actions {
  display: flex;
  gap: $space-4;
}

.avatar-action {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: $space-3;
  padding: $space-6;
  background: rgba($void, 0.5);
  border: 3px solid $accent-1;
  border-radius: $radius-2xl;
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    background: $accent-1;
    transform: scale(1.02);

    .action-text { color: $void; }
  }

  .action-icon {
    font-size: $text-4xl;
  }

  .action-text {
    font-family: $font-heading;
    font-size: $text-sm;
    font-weight: 700;
    text-transform: uppercase;
    color: $foreground;
  }
}
</style>
