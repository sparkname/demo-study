<template>
  <div class="login-page">
    <!-- 动态背景 -->
    <div class="animated-bg">
      <div class="blob blob-1"></div>
      <div class="blob blob-2"></div>
      <div class="blob blob-3"></div>
    </div>

    <!-- 头部 LOGO -->
    <div class="header-section animate-enter">
      <div class="logo-container">
        <div class="logo-circle">
          <span class="icon">💰</span>
        </div>
        <div class="logo-glow"></div>
      </div>
      <h1 class="app-name">Uni-Bounty</h1>
      <p class="app-slogan">校园悬赏 · 互助更简单</p>
    </div>
    
    <!-- 登录注册切换 -->
    <div class="mode-switch">
      <span :class="{ active: !isRegister }" @click="isRegister = false">登录</span>
      <span class="separator">/</span>
      <span :class="{ active: isRegister }" @click="isRegister = true">注册</span>
    </div>

    <!-- 登录/注册表单 -->
    <div class="login-card glass-card animate-enter animate-delay-1">
      <h2 class="form-title">{{ isRegister ? '创建账号' : '欢迎回来' }}</h2>
      
      <div class="form-content">
        <div class="input-group">
          <!-- 手机号 -->
          <div class="custom-field" :class="{ 'is-focus': activeField === 'phone' }">
            <span class="field-icon">📱</span>
            <input 
              v-model="phone"
              type="tel"
              placeholder="请输入手机号"
              maxlength="11"
              @focus="activeField = 'phone'"
              @blur="activeField = ''"
            />
          </div>
          
          <!-- 密码 -->
          <div class="custom-field" :class="{ 'is-focus': activeField === 'password' }">
            <span class="field-icon">🔒</span>
            <input 
              v-model="password"
              type="password"
              placeholder="请输入密码"
              @focus="activeField = 'password'"
              @blur="activeField = ''"
            />
          </div>

          <!-- 邀请码 (仅注册可见) -->
          <div v-if="isRegister" class="custom-field" :class="{ 'is-focus': activeField === 'inviteCode' }">
            <span class="field-icon">🎁</span>
            <input 
              v-model="inviteCode"
              type="text"
              placeholder="邀请码 (可选)"
              maxlength="6"
              @focus="activeField = 'inviteCode'"
              @blur="activeField = ''"
            />
          </div>
        </div>
        
        <div class="submit-area">
          <button 
            class="submit-btn active-scale" 
            :class="{ 'is-loading': logging }"
            @click="handleSubmit"
            :disabled="logging"
          >
            <span v-if="!logging">{{ isRegister ? '立即注册' : '立即登录' }}</span>
            <van-loading v-else color="#fff" size="20px" />
          </button>
        </div>
      </div>
      
      <!-- 测试账号提示 (仅登录) -->
      <div v-if="!isRegister" class="test-hint" @click="fillTestAccount">
        <span class="badge">TEST</span>
        <span class="text">点击填入测试账号</span>
      </div>
      
      <div class="agreement">
        <van-checkbox v-model="agreed" shape="square" icon-size="16" checked-color="#0066FF">
          <span class="text">
            {{ isRegister ? '注册' : '登录' }}即表示同意
            <a href="#" @click.stop>《用户协议》</a>
            和
            <a href="#" @click.stop>《隐私政策》</a>
          </span>
        </van-checkbox>
      </div>
    </div>
    
    <!-- 其他登录方式 -->
    <div class="other-login animate-enter animate-delay-2">
      <p class="divider">{{ isRegister ? '其他注册方式' : '其他登录方式' }}</p>
      <div class="icons">
        <div class="login-icon active-scale" @click="handleWechatLogin">
          <van-icon name="wechat" color="#fff" size="28" />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onUnmounted } from 'vue'
import { showSuccessToast, showFailToast, showToast } from 'vant'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { userApi } from '@/api/user'
import { vibrate } from '@/utils/helpers'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

// 表单数据
const phone = ref('') 
const password = ref('') 
const inviteCode = ref('')
const agreed = ref(false)
const activeField = ref('')
const isRegister = ref(false)

// 状态
const logging = ref(false)

// 填充测试账号
function fillTestAccount() {
  phone.value = '13800138001'
  password.value = '123456'
  agreed.value = true
  vibrate()
}

// 提交（登录或注册）
async function handleSubmit() {
  vibrate()
  
  // 1. 校验逻辑
  if (!/^1[3-9]\d{9}$/.test(phone.value)) {
    showToast({ message: '请输入正确的手机号', icon: 'warning-o' })
    return
  }
  
  if (!password.value || password.value.length < 6) {
    showToast({ message: '请输入至少6位密码', icon: 'warning-o' })
    return
  }
  
  if (!agreed.value) {
    showToast({ message: '请先同意用户协议', icon: 'warning-o' })
    return
  }
  
  logging.value = true
  
  try {
    let result
    if (isRegister.value) {
      // 注册逻辑
      result = await userApi.register({
        username: phone.value, // 使用手机号作为用户名
        password: password.value,
        phone: phone.value,
        inviteCode: inviteCode.value
      })
    } else {
      // 登录逻辑
      result = await userApi.loginByPassword({
        username: phone.value,
        password: password.value
      })
    }

    if (result.code === 200) {
      if (isRegister.value) {
        showSuccessToast('注册成功，请登录')
        isRegister.value = false // 切换回登录模式
        password.value = '' // 清空密码
      } else {
        // 保存 Token 和用户信息
        userStore.setToken(result.data.tokenInfo.tokenValue)
        userStore.setUserInfo(result.data.userInfo)
        
        showSuccessToast('登录成功')
        vibrate(100)
        
        setTimeout(() => {
          let targetPath = route.query.redirect
          if (!targetPath || targetPath === '/login') {
            targetPath = '/'
          }
          router.replace(targetPath)
        }, 500)
      }
    } else {
      showFailToast(result.msg || (isRegister.value ? '注册失败' : '登录失败'))
      vibrate([50, 50, 50])
    }
  
  } catch (error) {
    console.error(error)
    showFailToast(error?.message || '系统异常')
    vibrate([50, 50, 50])
  } finally {
    logging.value = false
  }
}

function handleWechatLogin() {
  vibrate()
  showToast({
    message: '微信登录功能接入中...',
    icon: 'smile-o'
  })
}
</script>

<style lang="scss" scoped>
.login-page {
  min-height: 100vh;
  position: relative;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 0 24px;
}

// ============ 动态背景 ============
.animated-bg {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: -1;
  background: #F2F5FF; // 淡蓝底色
  overflow: hidden;
  
  .blob {
    position: absolute;
    border-radius: 50%;
    filter: blur(60px);
    opacity: 0.6;
    animation: float-blob 10s infinite ease-in-out;
  }
  
  .blob-1 {
    width: 300px;
    height: 300px;
    background: #0066FF;
    top: -100px;
    left: -50px;
    animation-delay: 0s;
  }
  
  .blob-2 {
    width: 250px;
    height: 250px;
    background: #5E5CE6;
    bottom: -50px;
    right: -50px;
    animation-delay: -3s;
  }
  
  .blob-3 {
    width: 200px;
    height: 200px;
    background: #30D158;
    top: 40%;
    left: 40%;
    opacity: 0.4;
    animation-delay: -6s;
  }
}

@keyframes float-blob {
  0%, 100% { transform: translate(0, 0) scale(1); }
  33% { transform: translate(30px, -50px) scale(1.1); }
  66% { transform: translate(-20px, 20px) scale(0.9); }
}

// ============ 头部区域 ============
.header-section {
  text-align: center;
  margin-bottom: 40px;
  position: relative;
  z-index: 2;
  
  .logo-container {
    position: relative;
    width: 88px;
    height: 88px;
    margin: 0 auto 20px;
    
    .logo-circle {
      width: 100%;
      height: 100%;
      background: rgba(255, 255, 255, 0.9);
      backdrop-filter: blur(20px);
      border-radius: 30px;
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 10px 30px rgba(0, 102, 255, 0.2);
      position: relative;
      z-index: 2;
      border: 1px solid rgba(255, 255, 255, 0.8);
      
      .icon {
        font-size: 48px;
      }
    }
    
    .logo-glow {
      position: absolute;
      top: 50%;
      left: 50%;
      transform: translate(-50%, -50%);
      width: 120%;
      height: 120%;
      background: radial-gradient(circle, rgba(0, 102, 255, 0.4) 0%, transparent 70%);
      z-index: 1;
    }
  }
  
  .app-name {
    font-size: 32px;
    font-weight: 800;
    color: #1D1D1F;
    margin-bottom: 8px;
    letter-spacing: -0.5px;
  }
  
  .app-slogan {
    font-size: 15px;
    color: #86868B;
    letter-spacing: 1px;
    text-transform: uppercase;
  }
}

// ============ 模式切换 ============
.mode-switch {
  display: flex;
  justify-content: center;
  align-items: center;
  margin-bottom: 24px;
  font-size: 18px;
  font-weight: 600;
  
  span {
    color: #8E8E93;
    cursor: pointer;
    transition: all 0.3s;
    padding: 4px 12px;
    
    &.active {
      color: #0066FF;
      font-size: 20px;
    }
  }
  
  .separator {
    color: #E5E5EA;
    margin: 0 4px;
    cursor: default;
  }
}

// ============ 登录卡片 ============
.login-card {
  padding: 32px 24px;
  margin-bottom: 30px;
  
  .form-title {
    font-size: 24px;
    font-weight: 700;
    color: #1D1D1F;
    margin-bottom: 24px;
    text-align: center;
  }
}

.input-group {
  margin-bottom: 24px;
  
  .custom-field {
    background: #F5F5F7;
    border-radius: 16px;
    padding: 6px 16px;
    margin-bottom: 16px;
    display: flex;
    align-items: center;
    transition: all 0.3s ease;
    border: 1px solid transparent;
    height: 56px;
    
    &.is-focus {
      background: #fff;
      border-color: #0066FF;
      box-shadow: 0 4px 12px rgba(0, 102, 255, 0.1);
      transform: translateY(-1px);
    }
    
    .field-icon {
      font-size: 20px;
      margin-right: 12px;
    }
    
    input {
      flex: 1;
      border: none;
      background: transparent;
      outline: none;
      font-size: 16px;
      color: #1D1D1F;
      height: 100%;
      
      &::placeholder {
        color: #C7C7CC;
      }
    }
    
    .verify-btn {
      border: none;
      background: rgba(0, 102, 255, 0.1);
      color: #0066FF;
      font-size: 13px;
      padding: 6px 12px;
      border-radius: 8px;
      font-weight: 600;
      transition: all 0.2s;
      
      &:active {
        opacity: 0.7;
        transform: scale(0.95);
      }
      
      &.is-disabled {
        opacity: 0.5;
        background: #E5E5EA;
        color: #8E8E93;
      }
    }
  }
}

.submit-btn {
  width: 100%;
  height: 54px;
  background: linear-gradient(135deg, #0066FF 0%, #30ADFF 100%);
  border: none;
  border-radius: 27px;
  color: #fff;
  font-size: 18px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8px 20px rgba(0, 102, 255, 0.3);
  transition: all 0.3s;
  
  &:active {
    transform: scale(0.98);
  }
  
  &.is-loading {
    opacity: 0.8;
  }
}

.test-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  margin-top: 20px;
  padding: 10px;
  cursor: pointer;
  
  .badge {
    background: #E5E5EA;
    color: #86868B;
    font-size: 10px;
    padding: 2px 6px;
    border-radius: 4px;
    font-weight: 700;
  }
  
  .text {
    font-size: 12px;
    color: #86868B;
  }
  
  &:active {
    opacity: 0.6;
  }
}

.agreement {
  margin-top: 24px;
  display: flex;
  justify-content: center;
  
  :deep(.van-checkbox__label) {
    margin-left: 8px; // Fix formatting
  }

  .text {
    font-size: 12px;
    color: #86868B;
    line-height: 1.5;
    
    a {
      color: #0066FF;
      text-decoration: none;
      font-weight: 500;
    }
  }
}

// ============ 其他登录方式 ============
.other-login {
  text-align: center;
  margin-top: 20px;
  
  .divider {
    font-size: 12px;
    color: #C7C7CC;
    margin-bottom: 20px;
    position: relative;
    display: inline-block;
    padding: 0 10px;
    
    &::before, &::after {
      content: '';
      position: absolute;
      top: 50%;
      width: 40px;
      height: 1px;
      background: #E5E5EA;
    }
    
    &::before { right: 100%; }
    &::after { left: 100%; }
  }
  
  .icons {
    display: flex;
    justify-content: center;
    gap: 20px;
  }
  
  .login-icon {
    width: 48px;
    height: 48px;
    border-radius: 50%;
    background: #07C160;
    display: flex;
    align-items: center;
    justify-content: center;
    box-shadow: 0 4px 12px rgba(7, 193, 96, 0.3);
    cursor: pointer;
    transition: transform 0.2s;
    
    &:active {
      transform: scale(0.9);
    }
  }
}

// ============ 动画类 ============
.animate-enter {
  animation: slide-in-bottom 0.8s cubic-bezier(0.16, 1, 0.3, 1) forwards;
  opacity: 0;
}

.animate-delay-1 { animation-delay: 0.1s; }
.animate-delay-2 { animation-delay: 0.2s; }

@keyframes slide-in-bottom {
  from {
    opacity: 0;
    transform: translateY(40px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>