import axios from 'axios'
import { Toast } from 'vant'
import router from '@/router'

// 创建 axios 实例
const request = axios.create({
  baseURL: '/api',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json'
  }
})

// 请求拦截器
request.interceptors.request.use(
  (config) => {
    // 添加 Token - Sa-Token 使用 'satoken' 作为 header name
    const token = localStorage.getItem('token')
    if (token) {
      // Sa-Token 默认读取 'satoken' header
      config.headers['satoken'] = token
      // 同时也设置 Authorization 以兼容其他场景
      config.headers.Authorization = `Bearer ${token}`
    }
    
    // 添加设备信息
    config.headers['X-Device-Id'] = getDeviceId()
    config.headers['X-App-Version'] = '1.0.0'
    
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// 响应拦截器
request.interceptors.response.use(
  (response) => {
    const res = response.data
    
    // 正常响应
    if (res.code === 200) {
      return res
    }
    
    // 限流处理
    if (res.code === 429) {
      const retryAfter = res.data?.retryAfter || 3
      Toast.fail(`操作太频繁，${retryAfter}秒后再试`)
      return Promise.reject(res)
    }
    
    // 未登录或 Token 过期
    if (res.code === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      
      Toast.fail('登录已过期，请重新登录')
      
      router.push({
        path: '/login',
        query: { redirect: router.currentRoute.value.fullPath }
      })
      return Promise.reject(res)
    }
    
    // 其他错误
    return res
  },
  (error) => {
    // 网络错误
    if (error.message.includes('timeout')) {
      Toast.fail('请求超时，请检查网络')
    } else if (error.message.includes('Network Error')) {
      Toast.fail('网络异常，请检查连接')
    } else {
      Toast.fail('服务器开小差了')
    }
    
    return Promise.reject(error)
  }
)

// 获取设备 ID (简易实现)
function getDeviceId() {
  let deviceId = localStorage.getItem('deviceId')
  if (!deviceId) {
    deviceId = 'H5_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9)
    localStorage.setItem('deviceId', deviceId)
  }
  return deviceId
}

export default request
