import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { userApi } from '@/api/user'
import { Toast } from 'vant'
import { DEFAULT_AVATAR } from '@/utils/constants'

export const useUserStore = defineStore('user', () => {
  // 状态
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || '{}'))
  const unreadCount = ref(0)

  // 计算属性
  const isLoggedIn = computed(() => !!token.value)
  const userId = computed(() => userInfo.value?.userId || '')
  const nickname = computed(() => userInfo.value?.nickname || '游客')
  const avatar = computed(() => userInfo.value?.avatar || DEFAULT_AVATAR)
  const creditScore = computed(() => userInfo.value?.creditScore || 0)
  const balance = computed(() => userInfo.value?.balance || 0)

  // 登录
  async function login(phone, code) {
    try {
      const res = await userApi.login({ phone, code })

      // 兼容 SaResult 格式: { code, msg, data: { tokenInfo, userInfo } }
      const isSuccess = res.code === 200 || res.code === 0

      if (isSuccess && res.data) {
        // 从 tokenInfo 或直接 token 字段获取 token
        const tokenValue = res.data.tokenInfo?.tokenValue || res.data.token || ''
        const user = res.data.userInfo || res.data.user || res.data

        token.value = tokenValue
        userInfo.value = {
          userId: user.id || user.userId,
          username: user.username,
          nickname: user.nickname || user.username,
          avatar: user.avatar || DEFAULT_AVATAR,
          phone: user.phone,
          balance: user.balance || 0,
          creditScore: user.reputationScore || user.creditScore || 100,
          role: user.role
        }

        // 持久化存储
        localStorage.setItem('token', token.value)
        localStorage.setItem('userInfo', JSON.stringify(userInfo.value))

        return true
      }

      console.error('登录失败:', res.msg || res.message)
      return false
    } catch (error) {
      console.error('登录异常:', error)
      return false
    }
  }

  // 登出
  function logout() {
    token.value = ''
    userInfo.value = {}
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    Toast.success('已退出登录')
  }

  // 获取用户信息
  async function fetchUserInfo() {
    if (!token.value) return

    try {
      const res = await userApi.getProfile()
      if (res.code === 200) {
        userInfo.value = res.data
        localStorage.setItem('userInfo', JSON.stringify(res.data))
      }
    } catch (error) {
      console.error('获取用户信息失败:', error)
    }
  }

  // 更新余额
  function updateBalance(newBalance) {
    userInfo.value.balance = newBalance
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  // 更新用户信息（部分更新）
  function updateUserInfo(data) {
    userInfo.value = { ...userInfo.value, ...data }
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
  }

  // 更新未读消息数
  function setUnreadCount(count) {
    unreadCount.value = count
  }

  // 设置 Token
  function setToken(value) {
    token.value = value
    localStorage.setItem('token', value)
  }

  // 设置用户信息
  function setUserInfo(value) {
    userInfo.value = value
    localStorage.setItem('userInfo', JSON.stringify(value))
  }

  return {
    // 状态
    token,
    userInfo,
    unreadCount,

    // 计算属性
    isLoggedIn,
    userId,
    nickname,
    avatar,
    creditScore,
    balance,

    // 方法
    login,
    logout,
    fetchUserInfo,
    updateBalance,
    updateUserInfo,
    setUnreadCount,
    setToken,
    setUserInfo
  }
})
