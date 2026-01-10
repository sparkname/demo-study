<template>
  <div :class="cardClasses" @click="handleClick">
    <!-- Pattern Overlay -->
    <div class="card-pattern"></div>
    
    <!-- Floating Decorations -->
    <span v-if="showDecorations" class="card-decoration card-decoration--1">✨</span>
    <span v-if="showDecorations" class="card-decoration card-decoration--2">💫</span>
    
    <!-- Header -->
    <div v-if="$slots.header || title" class="card-header">
      <slot name="header">
        <h3 class="card-title">{{ title }}</h3>
        <p v-if="subtitle" class="card-subtitle">{{ subtitle }}</p>
      </slot>
    </div>
    
    <!-- Content -->
    <div class="card-content">
      <slot />
    </div>
    
    <!-- Footer -->
    <div v-if="$slots.footer" class="card-footer">
      <slot name="footer" />
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  title: {
    type: String,
    default: ''
  },
  subtitle: {
    type: String,
    default: ''
  },
  color: {
    type: String,
    default: 'pink',
    validator: v => ['pink', 'cyan', 'yellow', 'orange', 'purple'].includes(v)
  },
  borderStyle: {
    type: String,
    default: 'solid',
    validator: v => ['solid', 'dashed', 'double'].includes(v)
  },
  rotate: {
    type: Number,
    default: 0,
    validator: v => v >= -3 && v <= 3
  },
  hoverable: {
    type: Boolean,
    default: true
  },
  showDecorations: {
    type: Boolean,
    default: false
  },
  compact: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['click'])

const cardClasses = computed(() => [
  'max-card',
  `max-card--${props.color}`,
  `max-card--border-${props.borderStyle}`,
  `max-card--rotate-${props.rotate}`,
  {
    'max-card--hoverable': props.hoverable,
    'max-card--compact': props.compact
  }
])

function handleClick(e) {
  emit('click', e)
}
</script>

<style lang="scss" scoped>
.max-card {
  position: relative;
  background: rgba($void-light, 0.8);
  backdrop-filter: blur(12px);
  border: $border-base solid $accent-1;
  border-radius: $radius-2xl;
  padding: $space-6;
  overflow: hidden;
  transition: all $transition-base;

  // Pattern overlay
  .card-pattern {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    @include pattern-dots($accent-2, 20px);
    opacity: 0.12;
    pointer-events: none;
  }

  // Decorations
  .card-decoration {
    position: absolute;
    font-size: 20px;
    opacity: 0;
    transition: all 0.4s ease;
    pointer-events: none;
    z-index: 10;

    &--1 {
      top: -10px;
      right: 10px;
      animation: wiggle 1s ease-in-out infinite;
    }

    &--2 {
      bottom: -10px;
      left: 10px;
      animation: bounce-subtle 2s ease-in-out infinite;
    }
  }

  // Color variants
  &--pink {
    border-color: $accent-1;
    box-shadow: 6px 6px 0 $accent-3, 12px 12px 0 $accent-5;
  }

  &--cyan {
    border-color: $accent-2;
    box-shadow: 6px 6px 0 $accent-4, 12px 12px 0 $accent-1;
  }

  &--yellow {
    border-color: $accent-3;
    box-shadow: 6px 6px 0 $accent-1, 12px 12px 0 $accent-5;
  }

  &--orange {
    border-color: $accent-4;
    box-shadow: 6px 6px 0 $accent-2, 12px 12px 0 $accent-5;
  }

  &--purple {
    border-color: $accent-5;
    box-shadow: 6px 6px 0 $accent-1, 12px 12px 0 $accent-2;
  }

  // Border styles
  &--border-dashed {
    border-style: dashed;
  }

  &--border-double {
    border-style: double;
    border-width: 6px;
  }

  // Rotation
  &--rotate-1 { transform: rotate(1deg); }
  &--rotate-2 { transform: rotate(2deg); }
  &--rotate-3 { transform: rotate(3deg); }
  &--rotate--1 { transform: rotate(-1deg); }
  &--rotate--2 { transform: rotate(-2deg); }
  &--rotate--3 { transform: rotate(-3deg); }

  // Hoverable
  &--hoverable {
    cursor: pointer;

    &:hover {
      transform: translateY(-4px) scale(1.02);
      box-shadow: 10px 10px 0 $accent-3, 20px 20px 0 $accent-1, 30px 30px 0 $accent-2;

      .card-decoration {
        opacity: 1;
      }
    }

    &:active {
      transform: translateY(-2px) scale(1.01);
    }
  }

  // Compact
  &--compact {
    padding: $space-4;
  }
}

.card-header {
  position: relative;
  z-index: 1;
  padding-bottom: $space-4;
  margin-bottom: $space-4;
  border-bottom: $border-thin dashed rgba($foreground, 0.2);
}

.card-title {
  font-family: $font-heading;
  font-size: $text-xl;
  font-weight: 800;
  text-transform: uppercase;
  color: $foreground;
  @include text-shadow('sm');
  margin: 0;
}

.card-subtitle {
  font-size: $text-sm;
  color: rgba($foreground, 0.7);
  margin-top: $space-1;
}

.card-content {
  position: relative;
  z-index: 1;
  color: rgba($foreground, 0.9);
}

.card-footer {
  position: relative;
  z-index: 1;
  margin-top: $space-4;
  padding-top: $space-4;
  border-top: $border-thin dashed rgba($foreground, 0.2);
}
</style>
