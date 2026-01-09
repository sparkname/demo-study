import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'

// Vant 组件
import {
  ConfigProvider,
  Toast,
  Dialog,
  Notify,
  Lazyload
} from 'vant'
import 'vant/lib/index.css'

// 全局样式
import '@/styles/tailwind.css'
import '@/styles/global.scss'

const app = createApp(App)

// Pinia 状态管理
app.use(createPinia())

// 路由
app.use(router)

// Vant 全局配置
app.use(ConfigProvider)
app.use(Toast)
app.use(Dialog)
app.use(Notify)
app.use(Lazyload, {
  lazyComponent: true,
  loading: '/images/placeholder.png',
  error: '/images/error.png'
})

// 全局错误处理
app.config.errorHandler = (err, vm, info) => {
  console.error('Global Error:', err, info)
  Toast.fail('系统开小差了')
}

app.mount('#app')
