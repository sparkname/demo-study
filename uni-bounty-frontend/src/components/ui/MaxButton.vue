<template>
  <button 
    :class="buttonClasses" 
    :disabled="disabled || loading"
    @click="handleClick"
  >
    <span v-if="loading" class="btn-loading">
      <span class="loading-dot"></span>
      <span class="loading-dot"></span>
      <span class="loading-dot"></span>
    </span>
    <span v-else-if="icon" class="btn-icon">{{ icon }}</span>
    <span v-if="$slots.default && !loading" class="btn-text">
      <slot />
    </span>
  </button>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  variant: {
    type: String,
    default: 'primary', // primary, secondary, outline, ghost
    validator: v => ['primary', 'secondary', 'outline', 'ghost'].includes(v)
  },
  size: {
    type: String,
    default: 'md', // sm, md, lg
    validator: v => ['sm', 'md', 'lg'].includes(v)
  },
  color: {
    type: String,
    default: 'pink', // pink, cyan, yellow, orange, purple
    validator: v => ['pink', 'cyan', 'yellow', 'orange', 'purple'].includes(v)
  },
  icon: {
    type: String,
    default: ''
  },
  iconOnly: {
    type: Boolean,
    default: false
  },
  loading: {
    type: Boolean,
    default: false
  },
  disabled: {
    type: Boolean,
    default: false
  },
  block: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['click'])

const buttonClasses = computed(() => [
  'max-btn',
  `max-btn--${props.variant}`,
  `max-btn--${props.size}`,
  `max-btn--color-${props.color}`,
  {
    'max-btn--icon-only': props.iconOnly,
    'max-btn--loading': props.loading,
    'max-btn--block': props.block
  }
])

function handleClick(e) {
  if (!props.disabled && !props.loading) {
    emit('click', e)
  }
}
</script>

<style lang="scss" scoped>
.max-btn {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: $space-2;
  font-family: $font-heading;
  font-weight: 800;
  text-transform: uppercase;
  letter-spacing: 0.1em;
  border-radius: $radius-full;
  cursor: pointer;
  transition: all $transition-base;
  white-space: nowrap;
  user-select: none;
  overflow: hidden;

  // Sizes
  &--sm {
    height: 36px;
    padding: 0 $space-4;
    font-size: $text-xs;
  }

  &--md {
    height: 48px;
    padding: 0 $space-6;
    font-size: $text-sm;
  }

  &--lg {
    height: 56px;
    padding: 0 $space-8;
    font-size: $text-base;
  }

  // Primary variant
  &--primary {
    background: $gradient-neon;
    background-size: 200% auto;
    color: $foreground;
    border: $border-base solid $accent-3;
    box-shadow: $glow-multi, $shadow-hard-sm;

    &:hover:not(:disabled) {
      background-position: right center;
      transform: scale(1.05) translateY(-2px);
      box-shadow: $glow-lg, $shadow-hard-md;
    }

    &:active:not(:disabled) {
      transform: scale(0.95);
      box-shadow: $glow-pink;
    }
  }

  // Secondary variant
  &--secondary {
    background: transparent;
    color: $foreground;
    border: $border-base dashed currentColor;

    &:hover:not(:disabled) {
      border-style: solid;
      transform: scale(1.05);
    }

    &:active:not(:disabled) {
      transform: scale(0.95);
    }
  }

  // Outline variant
  &--outline {
    background: rgba($void-light, 0.5);
    color: $foreground;
    border: $border-base solid currentColor;
    box-shadow: 4px 4px 0 currentColor, 8px 8px 0 rgba($accent-1, 0.5);

    &:hover:not(:disabled) {
      transform: translate(-4px, -4px);
      box-shadow: 8px 8px 0 currentColor, 16px 16px 0 rgba($accent-1, 0.5);
    }

    &:active:not(:disabled) {
      transform: translate(0, 0);
      box-shadow: none;
    }
  }

  // Ghost variant
  &--ghost {
    background: transparent;
    color: $foreground;
    border: none;
    text-decoration: underline;
    text-decoration-color: currentColor;
    text-underline-offset: 4px;

    &:hover:not(:disabled) {
      text-decoration-thickness: 3px;
      transform: scale(1.05);
    }
  }

  // Color modifiers
  &--color-pink {
    --current-color: #{$accent-1};
    &.max-btn--secondary,
    &.max-btn--outline,
    &.max-btn--ghost {
      color: $accent-1;
      border-color: $accent-1;
    }
    &.max-btn--secondary:hover:not(:disabled) {
      background: $accent-1;
      color: $void;
    }
  }

  &--color-cyan {
    --current-color: #{$accent-2};
    &.max-btn--secondary,
    &.max-btn--outline,
    &.max-btn--ghost {
      color: $accent-2;
      border-color: $accent-2;
    }
    &.max-btn--secondary:hover:not(:disabled) {
      background: $accent-2;
      color: $void;
    }
  }

  &--color-yellow {
    --current-color: #{$accent-3};
    &.max-btn--secondary,
    &.max-btn--outline,
    &.max-btn--ghost {
      color: $accent-3;
      border-color: $accent-3;
    }
    &.max-btn--secondary:hover:not(:disabled) {
      background: $accent-3;
      color: $void;
    }
  }

  &--color-orange {
    --current-color: #{$accent-4};
    &.max-btn--secondary,
    &.max-btn--outline,
    &.max-btn--ghost {
      color: $accent-4;
      border-color: $accent-4;
    }
    &.max-btn--secondary:hover:not(:disabled) {
      background: $accent-4;
      color: $void;
    }
  }

  &--color-purple {
    --current-color: #{$accent-5};
    &.max-btn--secondary,
    &.max-btn--outline,
    &.max-btn--ghost {
      color: $accent-5;
      border-color: $accent-5;
    }
    &.max-btn--secondary:hover:not(:disabled) {
      background: $accent-5;
      color: $foreground;
    }
  }

  // Icon only
  &--icon-only {
    &.max-btn--sm {
      width: 36px;
      padding: 0;
    }
    &.max-btn--md {
      width: 48px;
      padding: 0;
    }
    &.max-btn--lg {
      width: 56px;
      padding: 0;
    }
  }

  // Block
  &--block {
    width: 100%;
  }

  // Disabled
  &:disabled {
    opacity: 0.5;
    cursor: not-allowed;
  }

  // Focus visible
  &:focus-visible {
    outline: none;
    box-shadow: 0 0 0 4px $accent-1, 0 0 0 8px rgba($accent-2, 0.5);
  }
}

.btn-icon {
  font-size: 1.2em;
}

.btn-loading {
  display: flex;
  align-items: center;
  gap: 4px;

  .loading-dot {
    width: 6px;
    height: 6px;
    background: currentColor;
    border-radius: 50%;
    animation: loading-bounce 1s ease-in-out infinite;

    &:nth-child(2) { animation-delay: 0.1s; }
    &:nth-child(3) { animation-delay: 0.2s; }
  }
}

@keyframes loading-bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.5; }
  40% { transform: scale(1); opacity: 1; }
}
</style>
