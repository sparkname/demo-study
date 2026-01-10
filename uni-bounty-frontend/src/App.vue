<template>
  <div class="app-container">
    <!-- Global Background Patterns -->
    <div class="app-backdrop"></div>
    
    <!-- Page Content -->
    <router-view v-slot="{ Component }">
      <transition name="page">
        <keep-alive :include="['TaskHall', 'Orders', 'Profile']">
          <component :is="Component" />
        </keep-alive>
      </transition>
    </router-view>
    
    <!-- Bottom Tab Bar -->
    <nav v-if="showTabbar" class="max-tabbar">
      <div class="tabbar-pattern"></div>
      
      <router-link 
        v-for="tab in tabs" 
        :key="tab.path"
        :to="tab.path"
        :class="['tabbar-item', { 'tabbar-item--active': isActiveTab(tab.path) }]"
      >
        <span class="tabbar-icon">{{ isActiveTab(tab.path) ? tab.activeIcon : tab.icon }}</span>
        <span class="tabbar-label">{{ tab.label }}</span>
        <span v-if="tab.badge" class="tabbar-badge">{{ tab.badge }}</span>
      </router-link>
      
      <!-- Center Publish Button -->
      <router-link to="/publish" class="tabbar-publish">
        <span class="publish-plus">+</span>
        <span class="publish-glow"></span>
      </router-link>
    </nav>
    
    <!-- Floating Decorations -->
    <div class="global-decorations" aria-hidden="true">
      <span class="deco deco-1">✨</span>
      <span class="deco deco-2">💫</span>
      <span class="deco deco-3">⚡</span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const userStore = useUserStore()

// Tab configuration
const tabs = computed(() => [
  { 
    path: '/', 
    label: '大厅', 
    icon: '🛖', 
    activeIcon: '🏠' 
  },
  { 
    path: '/orders', 
    label: '订单', 
    icon: '📋', 
    activeIcon: '📋',
    badge: userStore.unreadCount > 0 ? (userStore.unreadCount > 99 ? '99+' : userStore.unreadCount) : null
  },
  { 
    path: '/circle', 
    label: '社区', 
    icon: '🛡️', 
    activeIcon: '🛡️' 
  },
  { 
    path: '/profile', 
    label: '我的', 
    icon: '👤', 
    activeIcon: '👤' 
  }
])

// Routes that hide tabbar
const hideTabbarRoutes = [
  '/login', 
  '/task/', 
  '/order/', 
  '/chat', 
  '/address', 
  '/verification', 
  '/feedback', 
  '/search',
  '/ai-chat',
  '/dashboard',
  '/circle/create',
  '/circle/post',
  '/publish'
]

const showTabbar = computed(() => {
  return !hideTabbarRoutes.some(path => route.path.includes(path))
})

function isActiveTab(path) {
  if (path === '/') {
    return route.path === '/'
  }
  return route.path.startsWith(path)
}
</script>

<style lang="scss">
@import '@/styles/tailwind.css';
@import '@/styles/variables.scss';
@import '@/styles/global.scss';

// App Container
.app-container {
  min-height: 100vh;
  position: relative;
}

// Global backdrop with gradient mesh
.app-backdrop {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background:
    radial-gradient(ellipse at 10% 20%, rgba($accent-1, 0.08) 0%, transparent 40%),
    radial-gradient(ellipse at 90% 80%, rgba($accent-2, 0.08) 0%, transparent 40%),
    radial-gradient(ellipse at 50% 50%, rgba($accent-5, 0.05) 0%, transparent 50%),
    $void;
  z-index: -1;
}

// Global floating decorations
.global-decorations {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  pointer-events: none;
  z-index: 0;
  overflow: hidden;

  .deco {
    position: absolute;
    opacity: 0.3;
    filter: drop-shadow(0 0 10px rgba($accent-1, 0.5));
  }

  .deco-1 {
    top: 15%;
    right: 10%;
    font-size: 24px;
    animation: float 6s ease-in-out infinite;
  }

  .deco-2 {
    top: 60%;
    left: 5%;
    font-size: 20px;
    animation: wiggle 2s ease-in-out infinite;
  }

  .deco-3 {
    bottom: 20%;
    right: 15%;
    font-size: 28px;
    animation: bounce-subtle 3s ease-in-out infinite;
  }
}

// Tab Bar
.max-tabbar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  align-items: center;
  justify-content: space-around;
  height: 70px;
  padding-bottom: env(safe-area-inset-bottom);
  background: rgba($void-light, 0.95);
  backdrop-filter: blur(20px);
  border-top: $border-base solid $accent-1;
  z-index: 1000;

  .tabbar-pattern {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    @include pattern-dots($accent-2, 20px);
    opacity: 0.1;
    pointer-events: none;
  }
}

.tabbar-item {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px 16px;
  text-decoration: none;
  transition: all 0.3s ease;
  z-index: 1;

  .tabbar-icon {
    font-size: 24px;
    transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  }

  .tabbar-label {
    font-family: $font-heading;
    font-size: 11px;
    font-weight: 700;
    text-transform: uppercase;
    letter-spacing: 0.05em;
    color: rgba($foreground, 0.5);
    transition: all 0.3s ease;
  }

  .tabbar-badge {
    position: absolute;
    top: 0;
    right: 4px;
    min-width: 18px;
    height: 18px;
    padding: 0 5px;
    background: $accent-1;
    border: 2px solid $void;
    border-radius: 9px;
    font-size: 10px;
    font-weight: 800;
    color: $foreground;
    display: flex;
    align-items: center;
    justify-content: center;
  }

  &--active {
    .tabbar-icon {
      transform: scale(1.2);
      filter: drop-shadow(0 0 8px rgba($accent-1, 0.8));
    }

    .tabbar-label {
      color: $accent-1;
    }
  }
}

.tabbar-publish {
  position: relative;
  width: 60px;
  height: 60px;
  margin-top: -30px;
  background: $gradient-neon;
  background-size: 200% auto;
  border: 4px solid $accent-3;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  text-decoration: none;
  box-shadow: $glow-multi, $shadow-hard-sm;
  transition: all 0.3s ease;
  animation: pulse-glow 3s ease-in-out infinite;
  z-index: 2;

  .publish-plus {
    font-size: 32px;
    font-weight: 300;
    color: $foreground;
    line-height: 1;
    margin-top: -2px;
  }

  .publish-glow {
    position: absolute;
    top: -8px;
    left: -8px;
    right: -8px;
    bottom: -8px;
    border-radius: 50%;
    background: $gradient-neon;
    opacity: 0.3;
    filter: blur(12px);
    z-index: -1;
  }

  &:active {
    transform: scale(0.9);
  }
}

// Page transitions
.page-enter-active,
.page-leave-active {
  transition: all 0.3s ease;
}

.page-enter-from {
  opacity: 0;
  transform: translateX(20px);
}

.page-leave-to {
  opacity: 0;
  transform: translateX(-10px);
}
</style>
