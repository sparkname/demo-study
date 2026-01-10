<template>
  <div :class="avatarClasses" @click="$emit('click')">
    <img 
      v-if="src && !error" 
      :src="src" 
      :alt="alt"
      class="avatar-img"
      @error="handleError"
    />
    <span v-else class="avatar-fallback">
      {{ fallbackText }}
    </span>
    
    <!-- Online indicator -->
    <span v-if="showOnline" class="avatar-online"></span>
    
    <!-- Border glow -->
    <div class="avatar-glow"></div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  src: {
    type: String,
    default: ''
  },
  alt: {
    type: String,
    default: ''
  },
  size: {
    type: String,
    default: 'md',
    validator: v => ['xs', 'sm', 'md', 'lg', 'xl'].includes(v)
  },
  color: {
    type: String,
    default: 'pink',
    validator: v => ['pink', 'cyan', 'yellow', 'orange', 'purple'].includes(v)
  },
  shape: {
    type: String,
    default: 'circle',
    validator: v => ['circle', 'square', 'hexagon'].includes(v)
  },
  showOnline: {
    type: Boolean,
    default: false
  },
  fallback: {
    type: String,
    default: ''
  }
})

defineEmits(['click'])

const error = ref(false)

const avatarClasses = computed(() => [
  'max-avatar',
  `max-avatar--${props.size}`,
  `max-avatar--${props.color}`,
  `max-avatar--${props.shape}`
])

const fallbackText = computed(() => {
  if (props.fallback) return props.fallback
  if (props.alt) return props.alt.charAt(0).toUpperCase()
  return '👤'
})

function handleError() {
  error.value = true
}
</script>

<style lang="scss" scoped>
.max-avatar {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  overflow: visible;
  cursor: pointer;
  transition: all 0.3s ease;

  &:hover {
    transform: scale(1.05);

    .avatar-glow {
      opacity: 1;
    }
  }

  // Sizes
  &--xs { width: 32px; height: 32px; font-size: 14px; }
  &--sm { width: 40px; height: 40px; font-size: 16px; }
  &--md { width: 56px; height: 56px; font-size: 20px; }
  &--lg { width: 72px; height: 72px; font-size: 28px; }
  &--xl { width: 96px; height: 96px; font-size: 36px; }

  // Shapes
  &--circle {
    border-radius: 50%;

    .avatar-img,
    .avatar-fallback,
    .avatar-glow {
      border-radius: 50%;
    }
  }

  &--square {
    border-radius: $radius-xl;

    .avatar-img,
    .avatar-fallback,
    .avatar-glow {
      border-radius: $radius-xl;
    }
  }

  &--hexagon {
    clip-path: polygon(50% 0%, 100% 25%, 100% 75%, 50% 100%, 0% 75%, 0% 25%);

    .avatar-img,
    .avatar-fallback {
      clip-path: polygon(50% 0%, 100% 25%, 100% 75%, 50% 100%, 0% 75%, 0% 25%);
    }

    .avatar-glow {
      display: none;
    }
  }

  // Colors
  &--pink {
    --avatar-color: #{$accent-1};
    --avatar-glow: #{$glow-pink};
  }
  &--cyan {
    --avatar-color: #{$accent-2};
    --avatar-glow: #{$glow-cyan};
  }
  &--yellow {
    --avatar-color: #{$accent-3};
    --avatar-glow: #{$glow-yellow};
  }
  &--orange {
    --avatar-color: #{$accent-4};
    --avatar-glow: #{$glow-orange};
  }
  &--purple {
    --avatar-color: #{$accent-5};
    --avatar-glow: #{$glow-purple};
  }
}

.avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border: 3px solid var(--avatar-color);
}

.avatar-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, $void-light, $void);
  border: 3px solid var(--avatar-color);
  color: var(--avatar-color);
  font-family: $font-heading;
  font-weight: 800;
}

.avatar-online {
  position: absolute;
  bottom: 2px;
  right: 2px;
  width: 25%;
  height: 25%;
  min-width: 10px;
  min-height: 10px;
  background: $accent-2;
  border: 2px solid $void;
  border-radius: 50%;
  animation: pulse-glow 2s ease-in-out infinite;
}

.avatar-glow {
  position: absolute;
  top: -4px;
  left: -4px;
  right: -4px;
  bottom: -4px;
  background: transparent;
  box-shadow: var(--avatar-glow);
  opacity: 0;
  transition: opacity 0.3s ease;
  pointer-events: none;
  z-index: -1;
}
</style>
