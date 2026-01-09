import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/',
    name: 'TaskHall',
    component: () => import('@/views/TaskHall/index.vue'),
    meta: { title: '任务大厅', keepAlive: true }
  },
  {
    path: '/task/:id',
    name: 'TaskDetail',
    component: () => import('@/views/TaskDetail/index.vue'),
    meta: { title: '任务详情' }
  },
  {
    path: '/publish',
    name: 'Publish',
    component: () => import('@/views/Publish/index.vue'),
    meta: { title: '发布任务', requireAuth: true }
  },
  {
    path: '/orders',
    name: 'MyOrders',
    component: () => import('@/views/Orders/index.vue'),
    meta: { title: '我的订单', requireAuth: true }
  },
  {
    path: '/order/:id',
    name: 'OrderDetail',
    component: () => import('@/views/OrderDetail/index.vue'),
    meta: { title: '订单详情', requireAuth: true }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/Profile/index.vue'),
    meta: { title: '个人中心' }
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login/index.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/wallet',
    name: 'Wallet',
    component: () => import('@/views/Wallet/index.vue'),
    meta: { title: '我的钱包', requireAuth: true }
  },
  {
    path: '/messages',
    name: 'Messages',
    component: () => import('@/views/Messages/index.vue'),
    meta: { title: '消息通知', requireAuth: true }
  },
  {
    path: '/chat',
    name: 'Chat',
    component: () => import('@/views/Chat/index.vue'),
    meta: { title: '私聊', requireAuth: true }
  },
  {
    path: '/search',
    name: 'Search',
    component: () => import('@/views/Search/index.vue'),
    meta: { title: '搜索任务' }
  },
  {
    path: '/address',
    name: 'Address',
    component: () => import('@/views/Address/index.vue'),
    meta: { title: '地址管理', requireAuth: true }
  },
  {
    path: '/verification',
    name: 'Verification',
    component: () => import('@/views/Verification/index.vue'),
    meta: { title: '实名认证', requireAuth: true }
  },
  {
    path: '/help',
    name: 'Help',
    component: () => import('@/views/Help/index.vue'),
    meta: { title: '帮助中心' }
  },
  {
    path: '/feedback',
    name: 'Feedback',
    component: () => import('@/views/Feedback/index.vue'),
    meta: { title: '意见反馈', requireAuth: true }
  },
  {
    path: '/about',
    name: 'About',
    component: () => import('@/views/About/index.vue'),
    meta: { title: '关于我们' }
  },
  {
    path: '/invite',
    name: 'Invite',
    component: () => import('@/views/Invite/index.vue'),
    meta: { title: '邀请有礼', requireAuth: true }
  },
  {
    path: '/credit',
    name: 'Credit',
    component: () => import('@/views/Credit/index.vue'),
    meta: { title: '我的信誉', requireAuth: true }
  },
  // ========== 新模块路由 ==========
  {
    path: '/circle',
    name: 'Circle',
    component: () => import('@/views/Circle/index.vue'),
    meta: { title: '校园圈子' }
  },
  {
    path: '/circle/:id',
    name: 'PostDetail',
    component: () => import('@/views/Circle/PostDetail.vue'),
    meta: { title: '帖子详情' }
  },
  {
    path: '/circle/create',
    name: 'PostCreate',
    component: () => import('@/views/Circle/PostCreate.vue'),
    meta: { title: '发布帖子', requireAuth: true }
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: () => import('@/views/Dashboard/index.vue'),
    meta: { title: '数据大屏' }
  },
  {
    path: '/ai-chat',
    name: 'AiChat',
    component: () => import('@/views/AiChat/index.vue'),
    meta: { title: '智能客服' }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound/index.vue'),
    meta: { title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) {
      return savedPosition
    }
    return { top: 0 }
  }
})

// 路由守卫
router.beforeEach((to, from, next) => {
  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} - Uni-Bounty` : 'Uni-Bounty'

  // 需要登录的页面
  if (to.meta.requireAuth) {
    const userStore = useUserStore()
    if (!userStore.isLoggedIn) {
      next({
        path: '/login',
        query: { redirect: to.fullPath }
      })
      return
    }
  }

  next()
})

export default router
