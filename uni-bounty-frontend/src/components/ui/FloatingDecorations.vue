<template>
  <div class="floating-decorations" aria-hidden="true">
    <span 
      v-for="(deco, index) in decorations" 
      :key="index"
      class="floating-item"
      :class="deco.animation"
      :style="deco.style"
    >
      {{ deco.emoji }}
    </span>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  count: {
    type: Number,
    default: 8
  },
  emojis: {
    type: Array,
    default: () => ['✨', '💫', '⚡', '🌟', '💥', '🔥', '🚀', '💎', '🎯', '🎨']
  },
  seed: {
    type: Number,
    default: 42
  }
})

// Seeded random for consistent positions
function seededRandom(seed) {
  const x = Math.sin(seed++) * 10000
  return x - Math.floor(x)
}

const animations = [
  'animate-float',
  'animate-float-reverse',
  'animate-wiggle',
  'animate-bounce',
  'animate-spin-slow'
]

const sizes = ['20px', '24px', '28px', '32px', '40px', '48px']

const decorations = computed(() => {
  const items = []
  let seed = props.seed
  
  for (let i = 0; i < props.count; i++) {
    const emoji = props.emojis[Math.floor(seededRandom(seed++) * props.emojis.length)]
    const animation = animations[Math.floor(seededRandom(seed++) * animations.length)]
    const size = sizes[Math.floor(seededRandom(seed++) * sizes.length)]
    
    const top = `${Math.floor(seededRandom(seed++) * 90) + 5}%`
    const left = `${Math.floor(seededRandom(seed++) * 90) + 5}%`
    const delay = `${(seededRandom(seed++) * 4).toFixed(1)}s`
    const opacity = 0.3 + seededRandom(seed++) * 0.5
    
    items.push({
      emoji,
      animation,
      style: {
        top,
        left,
        fontSize: size,
        animationDelay: delay,
        opacity
      }
    })
  }
  
  return items
})
</script>

<style lang="scss" scoped>
.floating-decorations {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  pointer-events: none;
  overflow: hidden;
  z-index: -1;
}

.floating-item {
  position: absolute;
  filter: drop-shadow(0 0 8px rgba($accent-1, 0.5));
}

.animate-float {
  animation: float 6s ease-in-out infinite;
}

.animate-float-reverse {
  animation: float-reverse 5s ease-in-out infinite;
}

.animate-wiggle {
  animation: wiggle 1.5s ease-in-out infinite;
}

.animate-bounce {
  animation: bounce-subtle 2s ease-in-out infinite;
}

.animate-spin-slow {
  animation: spin 20s linear infinite;
}

@keyframes float {
  0%, 100% { transform: translateY(0) rotate(0deg); }
  50% { transform: translateY(-20px) rotate(5deg); }
}

@keyframes float-reverse {
  0%, 100% { transform: translateY(0) rotate(0deg); }
  50% { transform: translateY(20px) rotate(-5deg); }
}

@keyframes wiggle {
  0%, 100% { transform: rotate(-5deg); }
  50% { transform: rotate(5deg); }
}

@keyframes bounce-subtle {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-15px); }
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}
</style>
