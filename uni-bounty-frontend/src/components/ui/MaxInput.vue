<template>
  <div :class="inputWrapperClasses">
    <label v-if="label" :for="inputId" class="input-label">
      {{ label }}
      <span v-if="required" class="required-star">*</span>
    </label>
    
    <div class="input-container">
      <span v-if="prefixIcon" class="input-prefix">{{ prefixIcon }}</span>
      
      <input
        v-if="type !== 'textarea'"
        :id="inputId"
        ref="inputRef"
        :type="inputType"
        :value="modelValue"
        :placeholder="placeholder"
        :disabled="disabled"
        :readonly="readonly"
        :maxlength="maxlength"
        :class="inputClasses"
        @input="handleInput"
        @focus="handleFocus"
        @blur="handleBlur"
      />
      
      <textarea
        v-else
        :id="inputId"
        ref="inputRef"
        :value="modelValue"
        :placeholder="placeholder"
        :disabled="disabled"
        :readonly="readonly"
        :maxlength="maxlength"
        :rows="rows"
        :class="inputClasses"
        @input="handleInput"
        @focus="handleFocus"
        @blur="handleBlur"
      />
      
      <span v-if="suffixIcon" class="input-suffix" @click="handleSuffixClick">
        {{ suffixIcon }}
      </span>
      
      <span v-if="clearable && modelValue" class="input-clear" @click="handleClear">
        ✕
      </span>
    </div>
    
    <div v-if="showCount && maxlength" class="input-count">
      {{ String(modelValue || '').length }} / {{ maxlength }}
    </div>
    
    <div v-if="error" class="input-error">
      ⚠️ {{ error }}
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'

const props = defineProps({
  modelValue: {
    type: [String, Number],
    default: ''
  },
  type: {
    type: String,
    default: 'text'
  },
  label: {
    type: String,
    default: ''
  },
  placeholder: {
    type: String,
    default: ''
  },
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
  borderStyle: {
    type: String,
    default: 'solid',
    validator: v => ['solid', 'dashed'].includes(v)
  },
  prefixIcon: {
    type: String,
    default: ''
  },
  suffixIcon: {
    type: String,
    default: ''
  },
  clearable: {
    type: Boolean,
    default: false
  },
  disabled: {
    type: Boolean,
    default: false
  },
  readonly: {
    type: Boolean,
    default: false
  },
  required: {
    type: Boolean,
    default: false
  },
  error: {
    type: String,
    default: ''
  },
  maxlength: {
    type: Number,
    default: null
  },
  showCount: {
    type: Boolean,
    default: false
  },
  rows: {
    type: Number,
    default: 4
  }
})

const emit = defineEmits(['update:modelValue', 'focus', 'blur', 'clear', 'suffix-click'])

const inputRef = ref(null)
const isFocused = ref(false)
const inputId = computed(() => `input-${Math.random().toString(36).slice(2, 9)}`)

const inputType = computed(() => {
  if (props.type === 'password') return 'password'
  if (props.type === 'number') return 'number'
  if (props.type === 'email') return 'email'
  if (props.type === 'tel') return 'tel'
  return 'text'
})

const inputWrapperClasses = computed(() => [
  'max-input-wrapper',
  `max-input-wrapper--${props.color}`,
  {
    'max-input-wrapper--focused': isFocused.value,
    'max-input-wrapper--disabled': props.disabled,
    'max-input-wrapper--error': props.error
  }
])

const inputClasses = computed(() => [
  'max-input',
  `max-input--${props.size}`,
  `max-input--${props.borderStyle}`,
  {
    'max-input--has-prefix': props.prefixIcon,
    'max-input--has-suffix': props.suffixIcon || props.clearable,
    'max-input--textarea': props.type === 'textarea'
  }
])

function handleInput(e) {
  emit('update:modelValue', e.target.value)
}

function handleFocus(e) {
  isFocused.value = true
  emit('focus', e)
}

function handleBlur(e) {
  isFocused.value = false
  emit('blur', e)
}

function handleClear() {
  emit('update:modelValue', '')
  emit('clear')
  inputRef.value?.focus()
}

function handleSuffixClick() {
  emit('suffix-click')
}

function focus() {
  inputRef.value?.focus()
}

function blur() {
  inputRef.value?.blur()
}

defineExpose({ focus, blur })
</script>

<style lang="scss" scoped>
.max-input-wrapper {
  width: 100%;

  // Color variants
  &--pink { --input-color: #{$accent-1}; --input-glow: #{$glow-pink}; }
  &--cyan { --input-color: #{$accent-2}; --input-glow: #{$glow-cyan}; }
  &--yellow { --input-color: #{$accent-3}; --input-glow: #{$glow-yellow}; }
  &--orange { --input-color: #{$accent-4}; --input-glow: #{$glow-orange}; }
  &--purple { --input-color: #{$accent-5}; --input-glow: #{$glow-purple}; }

  &--disabled {
    opacity: 0.5;
    pointer-events: none;
  }

  &--error {
    .max-input {
      border-color: $accent-1 !important;
      animation: shake 0.4s ease;
    }
  }
}

.input-label {
  display: inline-block;
  font-family: $font-heading;
  font-size: $text-sm;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.15em;
  color: var(--input-color);
  margin-bottom: $space-2;
  transform: rotate(-1deg);

  .required-star {
    color: $accent-1;
    margin-left: $space-1;
  }
}

.input-container {
  position: relative;
  display: flex;
  align-items: center;
}

.max-input {
  width: 100%;
  font-family: $font-body;
  font-weight: 600;
  color: $foreground;
  background: rgba($void-light, 0.6);
  backdrop-filter: blur(10px);
  border: $border-base solid var(--input-color);
  outline: none;
  transition: all $transition-base;

  &::placeholder {
    color: rgba($foreground, 0.4);
  }

  &:focus {
    border-color: $accent-2;
    background: rgba($void-light, 0.8);
    box-shadow: 0 0 20px rgba($accent-2, 0.5), 0 0 0 4px rgba($accent-1, 0.3);
  }

  // Sizes
  &--sm {
    height: 40px;
    padding: 0 $space-4;
    font-size: $text-sm;
    border-radius: $radius-full;
  }

  &--md {
    height: 52px;
    padding: 0 $space-6;
    font-size: $text-base;
    border-radius: $radius-full;
  }

  &--lg {
    height: 60px;
    padding: 0 $space-8;
    font-size: $text-lg;
    border-radius: $radius-full;
  }

  // Border style
  &--dashed {
    border-style: dashed;
  }

  // With icons
  &--has-prefix {
    padding-left: $space-12;
  }

  &--has-suffix {
    padding-right: $space-12;
  }

  // Textarea
  &--textarea {
    border-radius: $radius-2xl;
    padding: $space-4 $space-6;
    min-height: 120px;
    resize: vertical;
    line-height: 1.6;
  }
}

.input-prefix,
.input-suffix,
.input-clear {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  font-size: $text-lg;
  color: rgba($foreground, 0.6);
  pointer-events: none;
}

.input-prefix {
  left: $space-4;
}

.input-suffix,
.input-clear {
  right: $space-4;
  cursor: pointer;
  pointer-events: auto;
  transition: all 0.2s ease;

  &:hover {
    color: $accent-1;
    transform: translateY(-50%) scale(1.1);
  }
}

.input-count {
  text-align: right;
  font-size: $text-xs;
  color: rgba($foreground, 0.5);
  margin-top: $space-1;
}

.input-error {
  margin-top: $space-2;
  font-size: $text-sm;
  color: $accent-1;
  font-weight: 600;
}

@keyframes shake {
  0%, 100% { transform: translateX(0); }
  20%, 60% { transform: translateX(-4px); }
  40%, 80% { transform: translateX(4px); }
}
</style>
