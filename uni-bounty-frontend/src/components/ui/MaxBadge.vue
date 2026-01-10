<template>
  <div :class="badgeClasses">
    <span v-if="icon" class="badge-icon">{{ icon }}</span>
    <span class="badge-text"><slot /></span>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  color: {
    type: String,
    default: 'pink',
    validator: v => ['pink', 'cyan', 'yellow', 'orange', 'purple'].includes(v)
  },
  size: {
    type: String,
    default: 'md',
    validator: v => ['sm', 'md', 'lg'].includes(v)
  },
  variant: {
    type: String,
    default: 'filled', // filled, outline, ghost
    validator: v => ['filled', 'outline', 'ghost'].includes(v)
  },
  icon: {
    type: String,
    default: ''
  },
  animated: {
    type: Boolean,
    default: false
  }
})

const badgeClasses = computed(() => [
  'max-badge',
  `max-badge--${props.color}`,
  `max-badge--${props.size}`,
  `max-badge--${props.variant}`,
  { 'max-badge--animated': props.animated }
])
</script>

<style lang="scss" scoped>
.max-badge {
  display: inline-flex;
  align-items: center;
  gap: $space-1;
  font-family: $font-heading;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.1em;
  border-radius: $radius-full;
  white-space: nowrap;
  transition: all 0.2s ease;

  // Sizes
  &--sm {
    padding: 2px $space-2;
    font-size: 10px;
  }

  &--md {
    padding: $space-1 $space-3;
    font-size: $text-xs;
  }

  &--lg {
    padding: $space-2 $space-4;
    font-size: $text-sm;
  }

  // Color + Variant combos
  @each $name, $color in (
    'pink': $accent-1,
    'cyan': $accent-2,
    'yellow': $accent-3,
    'orange': $accent-4,
    'purple': $accent-5
  ) {
    &--#{$name} {
      &.max-badge--filled {
        background: $color;
        color: if($name == 'yellow', $void, $foreground);
        border: 2px solid transparent;
      }

      &.max-badge--outline {
        background: rgba($color, 0.15);
        color: $color;
        border: 2px solid $color;
      }

      &.max-badge--ghost {
        background: transparent;
        color: $color;
        border: 2px dashed $color;
      }
    }
  }

  // Animated
  &--animated {
    animation: pulse-glow 2s ease-in-out infinite;
  }
}

.badge-icon {
  font-size: 1.1em;
}
</style>
