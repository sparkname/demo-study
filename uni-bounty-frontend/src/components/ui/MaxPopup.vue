<template>
  <Teleport to="body">
    <Transition name="popup">
      <div v-if="modelValue" class="max-popup-overlay" @click="handleOverlayClick">
        <div 
          :class="popupClasses" 
          @click.stop
        >
          <!-- Close Button -->
          <button v-if="closable" class="popup-close" @click="close">
            ✕
          </button>
          
          <!-- Header -->
          <div v-if="title || $slots.header" class="popup-header">
            <slot name="header">
              <h3 class="popup-title">{{ title }}</h3>
            </slot>
          </div>
          
          <!-- Content -->
          <div class="popup-content">
            <slot />
          </div>
          
          <!-- Footer -->
          <div v-if="$slots.footer" class="popup-footer">
            <slot name="footer" />
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup>
import { computed, watch } from 'vue'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  title: {
    type: String,
    default: ''
  },
  position: {
    type: String,
    default: 'center',
    validator: v => ['center', 'bottom', 'top'].includes(v)
  },
  color: {
    type: String,
    default: 'pink',
    validator: v => ['pink', 'cyan', 'yellow', 'orange', 'purple'].includes(v)
  },
  closable: {
    type: Boolean,
    default: true
  },
  closeOnOverlay: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits(['update:modelValue', 'close', 'open'])

const popupClasses = computed(() => [
  'max-popup',
  `max-popup--${props.position}`,
  `max-popup--${props.color}`
])

function close() {
  emit('update:modelValue', false)
  emit('close')
}

function handleOverlayClick() {
  if (props.closeOnOverlay) {
    close()
  }
}

watch(() => props.modelValue, (val) => {
  if (val) {
    emit('open')
    document.body.style.overflow = 'hidden'
  } else {
    document.body.style.overflow = ''
  }
})
</script>

<style lang="scss" scoped>
.max-popup-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba($void, 0.85);
  backdrop-filter: blur(8px);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  padding: $space-4;
}

.max-popup {
  position: relative;
  width: 100%;
  max-width: 400px;
  max-height: 85vh;
  background: rgba($void-light, 0.95);
  backdrop-filter: blur(20px);
  border: $border-base solid $accent-1;
  border-radius: $radius-3xl;
  padding: $space-8;
  overflow: hidden;
  display: flex;
  flex-direction: column;

  // Pattern
  &::before {
    content: '';
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    @include pattern-dots($accent-2, 24px);
    opacity: 0.1;
    pointer-events: none;
  }

  // Position variants
  &--center {
    box-shadow: $shadow-hard-lg, $glow-multi;
  }

  &--bottom {
    position: fixed;
    bottom: 0;
    left: 0;
    right: 0;
    max-width: 100%;
    border-bottom-left-radius: 0;
    border-bottom-right-radius: 0;
    padding-bottom: calc($space-8 + env(safe-area-inset-bottom));
    box-shadow: 0 -8px 32px rgba($accent-1, 0.3);
  }

  &--top {
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    max-width: 100%;
    border-top-left-radius: 0;
    border-top-right-radius: 0;
    padding-top: calc($space-8 + env(safe-area-inset-top));
    box-shadow: 0 8px 32px rgba($accent-1, 0.3);
  }

  // Color variants
  &--pink { border-color: $accent-1; }
  &--cyan { border-color: $accent-2; }
  &--yellow { border-color: $accent-3; }
  &--orange { border-color: $accent-4; }
  &--purple { border-color: $accent-5; }
}

.popup-close {
  position: absolute;
  top: $space-4;
  right: $space-4;
  width: 36px;
  height: 36px;
  background: rgba($accent-1, 0.2);
  border: 2px solid $accent-1;
  border-radius: 50%;
  color: $accent-1;
  font-size: $text-base;
  cursor: pointer;
  transition: all 0.2s ease;
  z-index: 10;

  &:hover {
    background: $accent-1;
    color: $void;
    transform: rotate(90deg) scale(1.1);
  }
}

.popup-header {
  position: relative;
  z-index: 1;
  padding-bottom: $space-4;
  margin-bottom: $space-4;
  border-bottom: $border-thin dashed rgba($foreground, 0.2);
}

.popup-title {
  font-family: $font-heading;
  font-size: $text-2xl;
  font-weight: 800;
  text-transform: uppercase;
  color: $foreground;
  @include text-shadow('md');
  margin: 0;
  padding-right: $space-10;
}

.popup-content {
  position: relative;
  z-index: 1;
  flex: 1;
  overflow-y: auto;
  color: rgba($foreground, 0.9);
}

.popup-footer {
  position: relative;
  z-index: 1;
  margin-top: $space-6;
  padding-top: $space-4;
  border-top: $border-thin dashed rgba($foreground, 0.2);
  display: flex;
  gap: $space-3;
  justify-content: flex-end;
}

// Transitions
.popup-enter-active,
.popup-leave-active {
  transition: all 0.3s ease;

  .max-popup {
    transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  }
}

.popup-enter-from,
.popup-leave-to {
  opacity: 0;

  .max-popup--center {
    transform: scale(0.9) translateY(20px);
  }

  .max-popup--bottom {
    transform: translateY(100%);
  }

  .max-popup--top {
    transform: translateY(-100%);
  }
}
</style>
