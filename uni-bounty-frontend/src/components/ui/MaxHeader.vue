<template>
  <header :class="headerClasses">
    <!-- Pattern overlay -->
    <div class="header-pattern"></div>
    
    <!-- Left section -->
    <div class="header-left">
      <button v-if="showBack" class="header-back" @click="handleBack">
        ←
      </button>
      <slot name="left" />
    </div>
    
    <!-- Title -->
    <div class="header-title">
      <slot name="title">
        <h1>{{ title }}</h1>
        <span v-if="subtitle" class="header-subtitle">{{ subtitle }}</span>
      </slot>
    </div>
    
    <!-- Right section -->
    <div class="header-right">
      <slot name="right" />
    </div>
    
    <!-- Floating decorations -->
    <span class="header-decoration header-decoration--1">✨</span>
    <span class="header-decoration header-decoration--2">💫</span>
  </header>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'

const props = defineProps({
  title: {
    type: String,
    default: ''
  },
  subtitle: {
    type: String,
    default: ''
  },
  showBack: {
    type: Boolean,
    default: false
  },
  color: {
    type: String,
    default: 'pink',
    validator: v => ['pink', 'cyan', 'yellow', 'orange', 'purple'].includes(v)
  },
  transparent: {
    type: Boolean,
    default: false
  },
  size: {
    type: String,
    default: 'md',
    validator: v => ['sm', 'md', 'lg'].includes(v)
  }
})

const emit = defineEmits(['back'])
const router = useRouter()

const headerClasses = computed(() => [
  'max-header',
  `max-header--${props.color}`,
  `max-header--${props.size}`,
  { 'max-header--transparent': props.transparent }
])

function handleBack() {
  emit('back')
  router.back()
}
</script>

<style lang="scss" scoped>
.max-header {
  position: sticky;
  top: 0;
  z-index: 100;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: $space-4 $space-4;
  padding-top: calc($space-4 + env(safe-area-inset-top));
  background: rgba($void-light, 0.9);
  backdrop-filter: blur(20px);
  border-bottom: $border-base solid;
  overflow: hidden;

  // Pattern
  .header-pattern {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    @include pattern-stripes($accent-3, 45deg);
    opacity: 0.15;
    pointer-events: none;
  }

  // Decorations
  .header-decoration {
    position: absolute;
    font-size: 16px;
    pointer-events: none;
    opacity: 0.7;

    &--1 {
      top: 10px;
      right: 20%;
      animation: float 4s ease-in-out infinite;
    }

    &--2 {
      bottom: 8px;
      left: 15%;
      animation: wiggle 2s ease-in-out infinite;
    }
  }

  // Color variants
  &--pink { border-color: $accent-1; }
  &--cyan { border-color: $accent-2; }
  &--yellow { border-color: $accent-3; }
  &--orange { border-color: $accent-4; }
  &--purple { border-color: $accent-5; }

  // Size variants
  &--sm {
    padding: $space-2 $space-4;
    padding-top: calc($space-2 + env(safe-area-inset-top));

    .header-title h1 {
      font-size: $text-lg;
    }
  }

  &--md {
    .header-title h1 {
      font-size: $text-2xl;
    }
  }

  &--lg {
    padding: $space-6 $space-4;
    padding-top: calc($space-6 + env(safe-area-inset-top));

    .header-title h1 {
      font-size: $text-3xl;
    }
  }

  // Transparent
  &--transparent {
    background: transparent;
    backdrop-filter: none;
    border-bottom: none;

    .header-pattern {
      display: none;
    }
  }
}

.header-left,
.header-right {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: $space-2;
  min-width: 48px;
}

.header-back {
  width: 40px;
  height: 40px;
  background: rgba($void, 0.5);
  border: 2px solid $accent-1;
  border-radius: 50%;
  color: $accent-1;
  font-size: 20px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    background: $accent-1;
    color: $void;
    transform: scale(1.1);
  }

  &:active {
    transform: scale(0.95);
  }
}

.header-title {
  position: relative;
  z-index: 1;
  flex: 1;
  text-align: center;

  h1 {
    font-family: $font-heading;
    font-weight: 800;
    text-transform: uppercase;
    color: $foreground;
    @include text-shadow('sm');
    margin: 0;
  }
}

.header-subtitle {
  display: block;
  font-size: $text-xs;
  font-weight: 600;
  color: rgba($foreground, 0.6);
  text-transform: uppercase;
  letter-spacing: 0.1em;
  margin-top: $space-1;
}
</style>
