<template>
  <van-config-provider :theme-vars="themeVars">
    <router-view v-slot="{ Component }">
      <transition name="page">
        <keep-alive :include="['TaskHall', 'MyTasks']">
          <component :is="Component" />
        </keep-alive>
      </transition>
    </router-view>
    
    <!-- 底部导航栏 -->
    <van-tabbar 
      v-if="showTabbar" 
      v-model="activeTab" 
      route 
      active-color="#0066FF"
      inactive-color="#86868B"
      safe-area-inset-bottom
      class="glass-tabbar"
      :border="false"
    >
      <van-tabbar-item to="/" icon="home-o">
        <template #icon="props">
          <span class="tab-icon">{{ props.active ? '🏠' : '🛖' }}</span>
        </template>
        大厅
      </van-tabbar-item>
      <van-tabbar-item to="/publish" icon="add-o">
        <template #icon="props">
          <div class="publish-btn">
            <span>+</span>
          </div>
        </template>
        发布
      </van-tabbar-item>
      <van-tabbar-item to="/orders" icon="orders-o" :badge="unreadOrderCount || ''">
        <template #icon="props">
          <span class="tab-icon">📋</span>
        </template>
        订单
      </van-tabbar-item>
      <van-tabbar-item to="/circle" icon="friends-o">
        <template #icon="props">
          <span class="tab-icon">🛡️</span>
        </template>
        社区
      </van-tabbar-item>
      <van-tabbar-item to="/profile" icon="user-o">
        <template #icon="props">
          <span class="tab-icon">👤</span>
        </template>
        我的
      </van-tabbar-item>
    </van-tabbar>
  </van-config-provider>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const userStore = useUserStore()

const activeTab = ref(0)

// 主题变量 - Modern iOS 风格
const themeVars = {
  // 主色调 (Vibrant Blue)
  primaryColor: '#0066FF',
  successColor: '#30D158',
  warningColor: '#FF9F0A',
  dangerColor: '#FF453A',
  
  // 文字颜色
  textColor: '#1D1D1F',
  textColor2: '#86868B',
  textColor3: '#AEAEB2',
  
  // 背景色
  background: '#F5F5F7',
  background2: '#FFFFFF',
  
  // 按钮
  buttonPrimaryBackground: '#0066FF',
  buttonPrimaryBorderColor: '#0066FF',
  buttonRadius: '14px',
  
  // 导航栏
  navBarBackground: 'rgba(255, 255, 255, 0.85)',
  navBarTitleTextColor: '#1D1D1F',
  
  // 标签栏
  tabbarBackground: 'transparent',
  tabbarItemActiveColor: '#0066FF',
  
  // 卡片
  cellBackground: '#FFFFFF',
  cellGroupBackground: 'transparent',
  
  // 圆角
  borderRadiusLg: '18px',
  borderRadiusMd: '12px',
  borderRadiusSm: '8px'
}

// 隐藏底部导航的页面
const hideTabbarRoutes = ['/login', '/task/', '/order/', '/chat', '/address', '/verification', '/feedback', '/search', '/ai-chat', '/dashboard', '/circle/create', '/circle/']
const showTabbar = computed(() => {
  return !hideTabbarRoutes.some(path => route.path.includes(path))
})

// 未读订单数
const unreadOrderCount = computed(() => userStore.unreadCount)
</script>

<style lang="scss">
.publish-btn {
  width: 52px;
  height: 52px;
  background: linear-gradient(135deg, #0066FF 0%, #30ADFF 100%);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: -24px;
  box-shadow: 0 8px 20px rgba(0, 102, 255, 0.35);
  transition: transform 0.2s cubic-bezier(0.34, 1.56, 0.64, 1);
  border: 4px solid rgba(255, 255, 255, 0.9);
  
  &:active {
    transform: scale(0.92);
    box-shadow: 0 4px 12px rgba(0, 102, 255, 0.25);
  }
  
  span {
    color: #fff;
    font-size: 30px;
    font-weight: 400;
    line-height: 1;
    margin-top: -2px;
  }
}

.tab-icon {
  font-size: 24px;
  filter: drop-shadow(0 2px 4px rgba(0,0,0,0.05));
  transition: transform 0.2s;
}

.van-tabbar-item--active .tab-icon {
  transform: scale(1.1);
  filter: drop-shadow(0 4px 8px rgba(0, 102, 255, 0.25));
}

// 玻璃拟态导航栏
.glass-tabbar {
  background: rgba(255, 255, 255, 0.85) !important;
  backdrop-filter: blur(24px) saturate(180%);
  -webkit-backdrop-filter: blur(24px) saturate(180%);
  border-top: 1px solid rgba(255, 255, 255, 0.5);
  box-shadow: 0 -4px 20px rgba(0, 0, 0, 0.03);
  padding-bottom: env(safe-area-inset-bottom);
}
</style>
