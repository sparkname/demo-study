import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'

// Vant components (still needed for some features)
import {
  ConfigProvider,
  Toast,
  Dialog,
  Notify,
  Lazyload,
  Loading
} from 'vant'
import 'vant/lib/index.css'

// Global styles (Maximalism Design System)
import '@/styles/tailwind.css'
import '@/styles/global.scss'

const app = createApp(App)

// Pinia state management
app.use(createPinia())

// Router
app.use(router)

// Vant global config (still used for dialogs and toasts as fallback)
app.use(ConfigProvider)
app.use(Toast)
app.use(Dialog)
app.use(Notify)
app.use(Loading)
app.use(Lazyload, {
  lazyComponent: true,
  loading: '/images/placeholder.png',
  error: '/images/error.png'
})

// Global error handler
app.config.errorHandler = (err, vm, info) => {
  console.error('Global Error:', err, info)
  // Use native alert as fallback if Toast is not available
  if (Toast && Toast.fail) {
    Toast.fail('系统开小差了')
  }
}

// Performance metrics (optional)
if (import.meta.env.DEV) {
  app.config.performance = true
}

app.mount('#app')
