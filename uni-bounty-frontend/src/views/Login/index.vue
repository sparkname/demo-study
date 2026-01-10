<template>
  <div class="login-page">
    <!-- Dynamic Background -->
    <div class="login-backdrop">
      <div class="blob blob-1"></div>
      <div class="blob blob-2"></div>
      <div class="blob blob-3"></div>
      <div class="blob blob-4"></div>
    </div>
    
    <!-- Pattern Overlay -->
    <div class="pattern-overlay"></div>
    
    <!-- Floating Decorations -->
    <FloatingDecorations :count="12" :seed="789" />
    
    <!-- Background Text -->
    <div class="bg-text">BOUNTY</div>

    <!-- Header Section -->
    <header class="login-header animate-slide-up">
      <div class="logo-container">
        <div class="logo-ring logo-ring--outer"></div>
        <div class="logo-ring logo-ring--inner"></div>
        <div class="logo-circle">
          <span class="logo-icon animate-float">💰</span>
        </div>
        <div class="logo-glow"></div>
      </div>
      
      <h1 class="app-name">
        <span class="text-gradient">Uni-Bounty</span>
      </h1>
      <p class="app-slogan">校园悬赏 · 互助更简单</p>
    </header>

    <!-- Mode Switch -->
    <div class="mode-switch animate-slide-up animate-delay-1">
      <button 
        :class="['mode-btn', { 'mode-btn--active': !isRegister }]"
        @click="isRegister = false"
      >
        <span class="mode-icon">🔑</span>
        <span class="mode-text">登录</span>
      </button>
      <div class="mode-divider"></div>
      <button 
        :class="['mode-btn', { 'mode-btn--active': isRegister }]"
        @click="isRegister = true"
      >
        <span class="mode-icon">✨</span>
        <span class="mode-text">注册</span>
      </button>
    </div>

    <!-- Login Card -->
    <div class="login-card animate-slide-up animate-delay-2">
      <div class="card-pattern"></div>
      
      <h2 class="form-title">
        {{ isRegister ? '创建账号' : '欢迎回来' }}
        <span class="title-emoji">{{ isRegister ? '🚀' : '👋' }}</span>
      </h2>
      
      <div class="form-content">
        <!-- Phone Input -->
        <div class="input-group">
          <MaxInput
            v-model="phone"
            type="tel"
            label="手机号"
            placeholder="请输入手机号"
            prefix-icon="📱"
            color="pink"
            :maxlength="11"
          />
        </div>
        
        <!-- Password Input -->
        <div class="input-group">
          <MaxInput
            v-model="password"
            type="password"
            label="密码"
            placeholder="请输入密码"
            prefix-icon="🔒"
            color="cyan"
          />
        </div>
        
        <!-- Invite Code (Register only) -->
        <div v-if="isRegister" class="input-group">
          <MaxInput
            v-model="inviteCode"
            label="邀请码"
            placeholder="邀请码 (可选)"
            prefix-icon="🎁"
            color="yellow"
            :maxlength="6"
          />
        </div>
        
        <!-- Submit Button -->
        <MaxButton 
          block 
          size="lg" 
          :loading="logging"
          @click="handleSubmit"
        >
          {{ isRegister ? '立即注册' : '立即登录' }}
        </MaxButton>
        
        <!-- Test Account Hint -->
        <button v-if="!isRegister" class="test-hint" @click="fillTestAccount">
          <span class="hint-badge">TEST</span>
          <span class="hint-text">点击填入测试账号</span>
        </button>
        
        <!-- Agreement -->
        <div class="agreement">
          <button 
            :class="['agree-checkbox', { 'agree-checkbox--checked': agreed }]"
            @click="agreed = !agreed"
          >
            <span v-if="agreed">✓</span>
          </button>
          <span class="agree-text">
            {{ isRegister ? '注册' : '登录' }}即表示同意
            <a href="#" @click.prevent>《用户协议》</a>
            和
            <a href="#" @click.prevent>《隐私政策》</a>
          </span>
        </div>
      </div>
      
      <!-- Card Decorations -->
      <span class="card-deco card-deco--1">💫</span>
      <span class="card-deco card-deco--2">✨</span>
    </div>

    <!-- Other Login Methods -->
    <div class="other-login animate-slide-up animate-delay-3">
      <div class="divider">
        <span class="divider-line"></span>
        <span class="divider-text">{{ isRegister ? '其他注册方式' : '其他登录方式' }}</span>
        <span class="divider-line"></span>
      </div>
      
      <div class="social-buttons">
        <button class="social-btn social-btn--wechat" @click="handleWechatLogin">
          <span class="social-icon">💬</span>
          <span class="social-text">微信</span>
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { userApi } from '@/api/user'
import { MaxButton, MaxInput, FloatingDecorations, showMaxToast } from '@/components/ui'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

// Form data
const phone = ref('')
const password = ref('')
const inviteCode = ref('')
const agreed = ref(false)
const isRegister = ref(false)

// State
const logging = ref(false)

// Fill test account
function fillTestAccount() {
  phone.value = '13800138001'
  password.value = '123456'
  agreed.value = true
  
  if (navigator.vibrate) {
    navigator.vibrate(50)
  }
}

// Submit
async function handleSubmit() {
  if (navigator.vibrate) {
    navigator.vibrate(30)
  }
  
  // Validation
  if (!/^1[3-9]\d{9}$/.test(phone.value)) {
    showMaxToast({ message: '请输入正确的手机号', type: 'warning' })
    return
  }
  
  if (!password.value || password.value.length < 6) {
    showMaxToast({ message: '请输入至少6位密码', type: 'warning' })
    return
  }
  
  if (!agreed.value) {
    showMaxToast({ message: '请先同意用户协议', type: 'warning' })
    return
  }
  
  logging.value = true
  
  try {
    let result
    if (isRegister.value) {
      result = await userApi.register({
        username: phone.value,
        password: password.value,
        phone: phone.value,
        inviteCode: inviteCode.value
      })
    } else {
      result = await userApi.loginByPassword({
        username: phone.value,
        password: password.value
      })
    }

    if (result.code === 200) {
      if (isRegister.value) {
        showMaxToast({ message: '注册成功，请登录', type: 'success' })
        isRegister.value = false
        password.value = ''
      } else {
        userStore.setToken(result.data.tokenInfo.tokenValue)
        userStore.setUserInfo(result.data.userInfo)
        
        showMaxToast({ message: '登录成功', type: 'success' })
        
        if (navigator.vibrate) {
          navigator.vibrate(100)
        }
        
        setTimeout(() => {
          let targetPath = route.query.redirect
          if (!targetPath || targetPath === '/login') {
            targetPath = '/'
          }
          router.replace(targetPath)
        }, 500)
      }
    } else {
      showMaxToast({ 
        message: result.msg || (isRegister.value ? '注册失败' : '登录失败'), 
        type: 'error' 
      })
    }
  
  } catch (error) {
    console.error(error)
    showMaxToast({ message: error?.message || '系统异常', type: 'error' })
  } finally {
    logging.value = false
  }
}

function handleWechatLogin() {
  if (navigator.vibrate) {
    navigator.vibrate(30)
  }
  showMaxToast({ message: '微信登录功能接入中...', type: 'info' })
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
  padding: $space-6;
}

// Dynamic Background
.login-backdrop {
  position: fixed;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  z-index: -2;
  background: $void;
  overflow: hidden;

  .blob {
    position: absolute;
    border-radius: 50%;
    filter: blur(80px);
    opacity: 0.5;
    animation: float-blob 12s infinite ease-in-out;
  }

  .blob-1 {
    width: 300px;
    height: 300px;
    background: $accent-1;
    top: -100px;
    left: -50px;
  }

  .blob-2 {
    width: 250px;
    height: 250px;
    background: $accent-5;
    bottom: -50px;
    right: -50px;
    animation-delay: -3s;
  }

  .blob-3 {
    width: 200px;
    height: 200px;
    background: $accent-2;
    top: 40%;
    left: 60%;
    opacity: 0.3;
    animation-delay: -6s;
  }

  .blob-4 {
    width: 180px;
    height: 180px;
    background: $accent-3;
    top: 20%;
    right: 20%;
    opacity: 0.25;
    animation-delay: -9s;
  }
}

@keyframes float-blob {
  0%, 100% { transform: translate(0, 0) scale(1); }
  33% { transform: translate(30px, -50px) scale(1.1); }
  66% { transform: translate(-20px, 20px) scale(0.9); }
}

.pattern-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  @include pattern-dots($accent-1, 30px);
  opacity: 0.15;
  pointer-events: none;
  z-index: -1;
}

.bg-text {
  position: fixed;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%) rotate(-10deg);
  font-family: $font-heading;
  font-size: 20vw;
  font-weight: 900;
  text-transform: uppercase;
  color: rgba($accent-5, 0.08);
  pointer-events: none;
  z-index: 0;
  white-space: nowrap;
}

// Header Section
.login-header {
  text-align: center;
  margin-bottom: $space-8;
  position: relative;
  z-index: 2;
}

.logo-container {
  position: relative;
  width: 100px;
  height: 100px;
  margin: 0 auto $space-5;

  .logo-ring {
    position: absolute;
    border-radius: 50%;
    border: 3px dashed;
    animation: spin 20s linear infinite;

    &--outer {
      top: -10px;
      left: -10px;
      right: -10px;
      bottom: -10px;
      border-color: $accent-1;
    }

    &--inner {
      top: -5px;
      left: -5px;
      right: -5px;
      bottom: -5px;
      border-color: $accent-2;
      animation-direction: reverse;
      animation-duration: 15s;
    }
  }

  .logo-circle {
    width: 100%;
    height: 100%;
    background: rgba($void-light, 0.9);
    backdrop-filter: blur(20px);
    border: $border-base solid $accent-3;
    border-radius: $radius-2xl;
    display: flex;
    align-items: center;
    justify-content: center;
    position: relative;
    z-index: 2;
    box-shadow: $shadow-hard-sm, $glow-multi;
  }

  .logo-icon {
    font-size: 48px;
  }

  .logo-glow {
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    width: 150%;
    height: 150%;
    background: radial-gradient(circle, rgba($accent-1, 0.4) 0%, transparent 60%);
    z-index: 1;
    animation: pulse-glow 3s ease-in-out infinite;
  }
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

.app-name {
  font-family: $font-heading;
  font-size: $text-4xl;
  font-weight: 900;
  margin: 0 0 $space-2;
  @include text-shadow('lg');
}

.app-slogan {
  font-size: $text-sm;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.2em;
  color: rgba($foreground, 0.6);
  margin: 0;
}

// Mode Switch
.mode-switch {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-4;
  margin-bottom: $space-6;
}

.mode-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: $space-1;
  padding: $space-3 $space-5;
  background: transparent;
  border: 2px solid transparent;
  border-radius: $radius-xl;
  cursor: pointer;
  transition: all 0.3s ease;

  .mode-icon {
    font-size: $text-2xl;
    transition: transform 0.3s ease;
  }

  .mode-text {
    font-family: $font-heading;
    font-size: $text-sm;
    font-weight: 700;
    text-transform: uppercase;
    color: rgba($foreground, 0.5);
  }

  &--active {
    border-color: $accent-1;
    background: rgba($accent-1, 0.1);

    .mode-icon {
      transform: scale(1.2);
    }

    .mode-text {
      color: $accent-1;
    }
  }

  &:hover:not(.mode-btn--active) {
    border-color: rgba($foreground, 0.2);
  }
}

.mode-divider {
  width: 2px;
  height: 40px;
  background: linear-gradient(180deg, transparent, $accent-5, transparent);
}

// Login Card
.login-card {
  position: relative;
  background: rgba($void-light, 0.85);
  backdrop-filter: blur(20px);
  border: $border-base solid $accent-1;
  border-radius: $radius-3xl;
  padding: $space-8;
  margin-bottom: $space-6;
  box-shadow: $shadow-hard-lg, $glow-multi;
  overflow: hidden;

  .card-pattern {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    @include pattern-stripes($accent-3, -45deg);
    opacity: 0.08;
    pointer-events: none;
  }

  .card-deco {
    position: absolute;
    opacity: 0.6;
    pointer-events: none;

    &--1 {
      top: -10px;
      right: 20px;
      font-size: 24px;
      animation: wiggle 2s ease-in-out infinite;
    }

    &--2 {
      bottom: -10px;
      left: 30px;
      font-size: 20px;
      animation: float 4s ease-in-out infinite;
    }
  }
}

.form-title {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-3;
  font-family: $font-heading;
  font-size: $text-2xl;
  font-weight: 800;
  text-transform: uppercase;
  color: $foreground;
  margin: 0 0 $space-6;
  position: relative;
  z-index: 1;
  @include text-shadow('md');

  .title-emoji {
    font-size: $text-3xl;
  }
}

.form-content {
  position: relative;
  z-index: 1;
}

.input-group {
  margin-bottom: $space-4;
}

// Test Hint
.test-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-2;
  width: 100%;
  margin-top: $space-4;
  padding: $space-3;
  background: transparent;
  border: 2px dashed rgba($foreground, 0.2);
  border-radius: $radius-lg;
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    border-color: $accent-2;
    background: rgba($accent-2, 0.1);
  }

  .hint-badge {
    padding: 2px 8px;
    background: $accent-5;
    color: $foreground;
    font-size: 10px;
    font-weight: 800;
    border-radius: $radius-sm;
    text-transform: uppercase;
  }

  .hint-text {
    font-size: $text-sm;
    color: rgba($foreground, 0.6);
  }
}

// Agreement
.agreement {
  display: flex;
  align-items: flex-start;
  gap: $space-3;
  margin-top: $space-6;
}

.agree-checkbox {
  flex-shrink: 0;
  width: 22px;
  height: 22px;
  background: transparent;
  border: 2px solid $accent-1;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: $void;
  font-size: 12px;
  font-weight: 800;
  cursor: pointer;
  transition: all 0.2s ease;

  &--checked {
    background: $accent-1;
  }
}

.agree-text {
  font-size: $text-sm;
  color: rgba($foreground, 0.6);
  line-height: 1.5;

  a {
    color: $accent-2;
    text-decoration: none;
    font-weight: 600;

    &:hover {
      text-decoration: underline;
    }
  }
}

// Other Login
.other-login {
  text-align: center;
}

.divider {
  display: flex;
  align-items: center;
  gap: $space-3;
  margin-bottom: $space-5;

  .divider-line {
    flex: 1;
    height: 2px;
    background: linear-gradient(90deg, transparent, rgba($foreground, 0.2), transparent);
  }

  .divider-text {
    font-size: $text-xs;
    font-weight: 700;
    text-transform: uppercase;
    letter-spacing: 0.1em;
    color: rgba($foreground, 0.4);
    white-space: nowrap;
  }
}

.social-buttons {
  display: flex;
  justify-content: center;
  gap: $space-4;
}

.social-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: $space-2;
  padding: $space-4;
  background: rgba($void-light, 0.8);
  border: 3px solid;
  border-radius: $radius-xl;
  cursor: pointer;
  transition: all 0.2s ease;

  &--wechat {
    border-color: #07C160;

    &:hover {
      background: #07C160;
      transform: scale(1.05);

      .social-text {
        color: $foreground;
      }
    }
  }

  .social-icon {
    font-size: $text-3xl;
  }

  .social-text {
    font-family: $font-heading;
    font-size: $text-xs;
    font-weight: 700;
    text-transform: uppercase;
    color: rgba($foreground, 0.7);
  }
}

// Animations
.animate-slide-up {
  animation: slideUp 0.6s cubic-bezier(0.16, 1, 0.3, 1) forwards;
  opacity: 0;
}

.animate-delay-1 { animation-delay: 0.1s; }
.animate-delay-2 { animation-delay: 0.2s; }
.animate-delay-3 { animation-delay: 0.3s; }

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
</style>