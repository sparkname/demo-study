<template>
  <div class="not-found-page">
    <div class="content">
      <div class="icon">🤷</div>
      <h1>404</h1>
      <p>页面走丢了...</p>
      <van-button type="primary" round @click="goHome">
        返回首页
      </van-button>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'

const router = useRouter()

function goHome() {
  router.replace('/')
}
</script>

<style lang="scss" scoped>
.not-found-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: $bg-color;
  
  .content {
    text-align: center;
    padding: 20px;
    
    .icon {
      font-size: 80px;
      margin-bottom: 20px;
    }
    
    h1 {
      font-family: $font-family-number;
      font-size: 72px;
      font-weight: 700;
      color: $primary-color;
      margin-bottom: 12px;
    }
    
    p {
      font-size: 16px;
      color: $text-secondary;
      margin-bottom: 32px;
    }
    
    .van-button {
      width: 140px;
      height: 44px;
    }
  }
}
</style>
