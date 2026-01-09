<template>
  <div class="success-animation">
    <div class="coins">
      <div v-for="i in 12" :key="i" class="coin" :style="getCoinStyle(i)">
        💰
      </div>
    </div>
    <div class="center-content">
      <div class="check-icon">✅</div>
      <h2 class="title">抢单成功!</h2>
      <p class="subtitle">赏金即将到账</p>
    </div>
    <div class="fireworks">
      <div v-for="i in 8" :key="i" class="firework" :style="getFireworkStyle(i)">
        🎉
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted } from 'vue'

const emit = defineEmits(['complete'])

// 生成金币样式
function getCoinStyle(index) {
  const angle = (index / 12) * 360
  const delay = index * 0.1
  return {
    '--angle': `${angle}deg`,
    '--delay': `${delay}s`
  }
}

// 生成烟花样式
function getFireworkStyle(index) {
  const x = Math.random() * 100
  const y = Math.random() * 60
  const delay = index * 0.15
  return {
    left: `${x}%`,
    top: `${y}%`,
    '--delay': `${delay}s`
  }
}

onMounted(() => {
  // 2秒后通知完成
  setTimeout(() => {
    emit('complete')
  }, 2000)
})
</script>

<style lang="scss" scoped>
.success-animation {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  overflow: hidden;
}

// 金币掉落
.coins {
  position: absolute;
  width: 200px;
  height: 200px;
}

.coin {
  position: absolute;
  left: 50%;
  top: 50%;
  font-size: 32px;
  animation: coinFly 1.5s ease-out var(--delay) forwards;
  opacity: 0;
}

@keyframes coinFly {
  0% {
    opacity: 0;
    transform: translate(-50%, -50%) rotate(0deg);
  }
  20% {
    opacity: 1;
  }
  100% {
    opacity: 0;
    transform: 
      translate(
        calc(-50% + cos(var(--angle)) * 150px),
        calc(-50% + sin(var(--angle)) * 150px)
      )
      rotate(720deg);
  }
}

// 中心内容
.center-content {
  text-align: center;
  z-index: 10;
  animation: popIn 0.5s ease-out;
  
  .check-icon {
    font-size: 64px;
    margin-bottom: 16px;
    animation: bounce 0.6s ease-out 0.3s;
  }
  
  .title {
    font-size: 24px;
    color: #fff;
    font-weight: 700;
    margin-bottom: 8px;
    text-shadow: 0 2px 10px rgba(0,0,0,0.3);
  }
  
  .subtitle {
    font-size: 14px;
    color: rgba(255,255,255,0.8);
  }
}

@keyframes popIn {
  0% {
    opacity: 0;
    transform: scale(0.5);
  }
  50% {
    transform: scale(1.1);
  }
  100% {
    opacity: 1;
    transform: scale(1);
  }
}

@keyframes bounce {
  0%, 100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-20px);
  }
}

// 烟花
.fireworks {
  position: absolute;
  width: 100%;
  height: 100%;
  pointer-events: none;
}

.firework {
  position: absolute;
  font-size: 40px;
  animation: fireworkPop 1s ease-out var(--delay) forwards;
  opacity: 0;
}

@keyframes fireworkPop {
  0% {
    opacity: 0;
    transform: scale(0) rotate(0deg);
  }
  50% {
    opacity: 1;
    transform: scale(1.5) rotate(180deg);
  }
  100% {
    opacity: 0;
    transform: scale(0.5) rotate(360deg);
  }
}
</style>
