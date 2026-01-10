<template>
  <Teleport to="body">
    <Transition name="toast">
      <div v-if="visible" :class="toastClasses">
        <span v-if="icon" class="toast-icon">{{ icon }}</span>
        <span class="toast-message">{{ message }}</span>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup>
import { ref, computed, watch } from 'vue'

const props = defineProps({
  message: {
    type: String,
    default: ''
  },
  type: {
    type: String,
    default: 'info',
    validator: v => ['success', 'error', 'warning', 'info', 'loading'].includes(v)
  },
  duration: {
    type: Number,
    default: 2000
  },
  position: {
    type: String,
    default: 'top',
    validator: v => ['top', 'center', 'bottom'].includes(v)
  }
})

const visible = ref(false)
let timer = null

const icon = computed(() => {
  const icons = {
    success: '✅',
    error: '❌',
    warning: '⚠️',
    info: '💡',
    loading: '⏳'
  }
  return icons[props.type]
})

const toastClasses = computed(() => [
  'max-toast',
  `max-toast--${props.type}`,
  `max-toast--${props.position}`
])

function show() {
  visible.value = true
  if (timer) clearTimeout(timer)
  if (props.duration > 0 && props.type !== 'loading') {
    timer = setTimeout(() => {
      visible.value = false
    }, props.duration)
  }
}

function hide() {
  visible.value = false
  if (timer) clearTimeout(timer)
}

watch(() => props.message, (val) => {
  if (val) show()
})

defineExpose({ show, hide })
</script>

<style lang="scss" scoped>
.max-toast {
  position: fixed;
  left: 50%;
  transform: translateX(-50%);
  display: flex;
  align-items: center;
  gap: $space-2;
  padding: $space-3 $space-5;
  background: rgba($void-light, 0.95);
  backdrop-filter: blur(20px);
  border: $border-base solid;
  border-radius: $radius-full;
  font-family: $font-heading;
  font-weight: 700;
  font-size: $text-sm;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  white-space: nowrap;
  z-index: 2000;
  box-shadow: $shadow-hard-sm, $glow-multi;

  // Positions
  &--top {
    top: calc(env(safe-area-inset-top) + 20px);
  }

  &--center {
    top: 50%;
    transform: translate(-50%, -50%);
  }

  &--bottom {
    bottom: calc(env(safe-area-inset-bottom) + 80px);
  }

  // Types
  &--success {
    border-color: $accent-2;
    color: $accent-2;
  }

  &--error {
    border-color: $accent-1;
    color: $accent-1;
  }

  &--warning {
    border-color: $accent-3;
    color: $accent-3;
  }

  &--info {
    border-color: $accent-5;
    color: $accent-5;
  }

  &--loading {
    border-color: $accent-4;
    color: $accent-4;

    .toast-icon {
      animation: spin 1s linear infinite;
    }
  }
}

.toast-icon {
  font-size: $text-lg;
}

.toast-message {
  color: $foreground;
}

// Transitions
.toast-enter-active,
.toast-leave-active {
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.toast-enter-from {
  opacity: 0;
  transform: translateX(-50%) translateY(-20px) scale(0.9);
}

.toast-leave-to {
  opacity: 0;
  transform: translateX(-50%) translateY(-10px) scale(0.95);
}

@keyframes spin {
  from { transform: rotate(0deg); }
  to { transform: rotate(360deg); }
}
</style>
