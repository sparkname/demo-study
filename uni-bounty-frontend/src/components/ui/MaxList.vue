<template>
  <div :class="listClasses">
    <!-- Pull to Refresh -->
    <div 
      v-if="pullRefresh"
      class="pull-indicator"
      :class="{ 'pull-indicator--active': isPulling }"
    >
      <span class="pull-icon" :class="{ 'pull-icon--loading': isRefreshing }">
        {{ isRefreshing ? '⏳' : '🔄' }}
      </span>
      <span class="pull-text">
        {{ isRefreshing ? '刷新中...' : (isPulling ? '松开刷新' : '下拉刷新') }}
      </span>
    </div>

    <!-- List Content -->
    <div 
      ref="listRef"
      class="list-content"
      @scroll="handleScroll"
    >
      <slot />
      
      <!-- Loading More -->
      <div v-if="loading" class="list-loading">
        <span class="loading-emoji">✨</span>
        <span class="loading-emoji">💫</span>
        <span class="loading-emoji">⚡</span>
        <span class="loading-text">加载中...</span>
      </div>
      
      <!-- Finished -->
      <div v-else-if="finished" class="list-finished">
        <span class="finished-decoration">🎉</span>
        <span class="finished-text">{{ finishedText }}</span>
        <span class="finished-decoration">🎉</span>
      </div>
      
      <!-- Error -->
      <div v-else-if="error" class="list-error" @click="$emit('retry')">
        <span class="error-icon">😵</span>
        <span class="error-text">{{ errorText }}</span>
        <span class="error-retry">点击重试</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'

const props = defineProps({
  loading: {
    type: Boolean,
    default: false
  },
  finished: {
    type: Boolean,
    default: false
  },
  error: {
    type: Boolean,
    default: false
  },
  finishedText: {
    type: String,
    default: '没有更多了~'
  },
  errorText: {
    type: String,
    default: '加载失败'
  },
  offset: {
    type: Number,
    default: 100
  },
  pullRefresh: {
    type: Boolean,
    default: false
  },
  color: {
    type: String,
    default: 'pink'
  }
})

const emit = defineEmits(['load', 'refresh', 'retry'])

const listRef = ref(null)
const isPulling = ref(false)
const isRefreshing = ref(false)

const listClasses = computed(() => [
  'max-list',
  `max-list--${props.color}`,
  {
    'max-list--refreshing': isRefreshing.value
  }
])

function handleScroll(e) {
  if (props.loading || props.finished || props.error) return
  
  const { scrollTop, scrollHeight, clientHeight } = e.target
  if (scrollHeight - scrollTop - clientHeight < props.offset) {
    emit('load')
  }
}

// Touch handling for pull refresh
let startY = 0

function handleTouchStart(e) {
  if (!props.pullRefresh || isRefreshing.value) return
  startY = e.touches[0].clientY
}

function handleTouchMove(e) {
  if (!props.pullRefresh || isRefreshing.value) return
  const currentY = e.touches[0].clientY
  if (currentY - startY > 60 && listRef.value?.scrollTop === 0) {
    isPulling.value = true
  }
}

function handleTouchEnd() {
  if (isPulling.value) {
    isPulling.value = false
    isRefreshing.value = true
    emit('refresh')
    // Auto stop after 3s as fallback
    setTimeout(() => {
      isRefreshing.value = false
    }, 3000)
  }
}

function stopRefresh() {
  isRefreshing.value = false
}

onMounted(() => {
  if (props.pullRefresh && listRef.value) {
    listRef.value.addEventListener('touchstart', handleTouchStart)
    listRef.value.addEventListener('touchmove', handleTouchMove)
    listRef.value.addEventListener('touchend', handleTouchEnd)
  }
})

onUnmounted(() => {
  if (listRef.value) {
    listRef.value.removeEventListener('touchstart', handleTouchStart)
    listRef.value.removeEventListener('touchmove', handleTouchMove)
    listRef.value.removeEventListener('touchend', handleTouchEnd)
  }
})

defineExpose({ stopRefresh })
</script>

<style lang="scss" scoped>
.max-list {
  position: relative;
  height: 100%;
  overflow: hidden;

  &--pink { --list-color: #{$accent-1}; }
  &--cyan { --list-color: #{$accent-2}; }
  &--yellow { --list-color: #{$accent-3}; }
  &--orange { --list-color: #{$accent-4}; }
  &--purple { --list-color: #{$accent-5}; }
}

.pull-indicator {
  position: absolute;
  top: -60px;
  left: 0;
  right: 0;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-2;
  font-family: $font-heading;
  font-size: $text-sm;
  font-weight: 700;
  text-transform: uppercase;
  color: var(--list-color);
  transition: transform 0.3s ease;

  &--active {
    transform: translateY(60px);
  }

  .pull-icon {
    font-size: $text-xl;
    transition: transform 0.3s ease;

    &--loading {
      animation: spin 1s linear infinite;
    }
  }
}

.list-content {
  height: 100%;
  overflow-y: auto;
  -webkit-overflow-scrolling: touch;
}

.list-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-2;
  padding: $space-6;
  font-family: $font-heading;
  font-weight: 700;
  text-transform: uppercase;
  color: rgba($foreground, 0.7);

  .loading-emoji {
    font-size: $text-xl;
    animation: bounce-subtle 0.8s ease-in-out infinite;

    &:nth-child(2) { animation-delay: 0.2s; }
    &:nth-child(3) { animation-delay: 0.4s; }
  }

  .loading-text {
    margin-left: $space-2;
  }
}

.list-finished {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: $space-3;
  padding: $space-6;
  font-family: $font-heading;
  font-size: $text-sm;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.1em;
  color: rgba($foreground, 0.5);

  .finished-decoration {
    font-size: $text-lg;
    animation: wiggle 1s ease-in-out infinite;
  }
}

.list-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: $space-2;
  padding: $space-8;
  cursor: pointer;
  transition: transform 0.2s ease;

  &:active {
    transform: scale(0.98);
  }

  .error-icon {
    font-size: $text-4xl;
    animation: wiggle 0.5s ease-in-out;
  }

  .error-text {
    font-family: $font-heading;
    font-weight: 700;
    color: $accent-1;
  }

  .error-retry {
    font-size: $text-sm;
    color: rgba($foreground, 0.5);
    text-decoration: underline;
    text-underline-offset: 4px;
  }
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}

@keyframes bounce-subtle {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}

@keyframes wiggle {
  0%, 100% { transform: rotate(-5deg); }
  50% { transform: rotate(5deg); }
}
</style>
