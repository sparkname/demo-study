<template>
  <div :class="tabsClasses">
    <!-- Tab Headers -->
    <div class="tabs-header">
      <div class="tabs-nav" ref="navRef">
        <button
          v-for="(tab, index) in tabs"
          :key="tab.name"
          :class="['tab-item', { 'tab-item--active': modelValue === tab.name }]"
          :style="getTabStyle(index)"
          @click="handleTabClick(tab.name)"
        >
          <span v-if="tab.icon" class="tab-icon">{{ tab.icon }}</span>
          <span class="tab-label">{{ tab.title }}</span>
          <span v-if="tab.badge" class="tab-badge">{{ tab.badge }}</span>
        </button>
        
        <!-- Active Indicator -->
        <div class="tab-indicator" :style="indicatorStyle"></div>
      </div>
    </div>
    
    <!-- Tab Content -->
    <div class="tabs-content">
      <slot />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, nextTick } from 'vue'

const props = defineProps({
  modelValue: {
    type: String,
    required: true
  },
  tabs: {
    type: Array,
    required: true,
    // Each tab: { name: string, title: string, icon?: string, badge?: string|number }
  },
  color: {
    type: String,
    default: 'pink',
    validator: v => ['pink', 'cyan', 'yellow', 'orange', 'purple'].includes(v)
  },
  sticky: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

const navRef = ref(null)
const indicatorStyle = ref({})

const tabsClasses = computed(() => [
  'max-tabs',
  `max-tabs--${props.color}`,
  { 'max-tabs--sticky': props.sticky }
])

const colors = ['pink', 'cyan', 'yellow', 'orange', 'purple']

function getTabStyle(index) {
  const color = colors[index % colors.length]
  return {
    '--tab-color': `var(--accent-${color})`
  }
}

function handleTabClick(name) {
  emit('update:modelValue', name)
  emit('change', name)
  updateIndicator()
}

function updateIndicator() {
  nextTick(() => {
    if (!navRef.value) return
    const activeTab = navRef.value.querySelector('.tab-item--active')
    if (activeTab) {
      indicatorStyle.value = {
        left: `${activeTab.offsetLeft}px`,
        width: `${activeTab.offsetWidth}px`
      }
    }
  })
}

watch(() => props.modelValue, updateIndicator)

onMounted(() => {
  updateIndicator()
  window.addEventListener('resize', updateIndicator)
})
</script>

<style lang="scss" scoped>
$accent-pink: #FF3AF2;
$accent-cyan: #00F5D4;
$accent-yellow: #FFE600;
$accent-orange: #FF6B35;
$accent-purple: #7B2FFF;

.max-tabs {
  --accent-pink: #{$accent-pink};
  --accent-cyan: #{$accent-cyan};
  --accent-yellow: #{$accent-yellow};
  --accent-orange: #{$accent-orange};
  --accent-purple: #{$accent-purple};

  &--pink { --active-color: #{$accent-pink}; }
  &--cyan { --active-color: #{$accent-cyan}; }
  &--yellow { --active-color: #{$accent-yellow}; }
  &--orange { --active-color: #{$accent-orange}; }
  &--purple { --active-color: #{$accent-purple}; }

  &--sticky {
    .tabs-header {
      position: sticky;
      top: 0;
      z-index: 50;
    }
  }
}

.tabs-header {
  background: rgba($void-light, 0.9);
  backdrop-filter: blur(20px);
  border-bottom: $border-base solid rgba($foreground, 0.1);
  padding: $space-2 $space-4;
}

.tabs-nav {
  position: relative;
  display: flex;
  gap: $space-1;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
  scrollbar-width: none;

  &::-webkit-scrollbar {
    display: none;
  }
}

.tab-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: $space-2;
  padding: $space-3 $space-4;
  background: transparent;
  border: none;
  font-family: $font-heading;
  font-size: $text-sm;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.05em;
  color: rgba($foreground, 0.6);
  white-space: nowrap;
  cursor: pointer;
  transition: all 0.3s ease;
  border-radius: $radius-lg;

  &:hover {
    color: rgba($foreground, 0.9);
    background: rgba($foreground, 0.05);
  }

  &--active {
    color: var(--active-color);

    .tab-icon {
      animation: bounce-subtle 0.5s ease;
    }
  }
}

.tab-icon {
  font-size: $text-lg;
}

.tab-label {
  transition: transform 0.2s ease;
}

.tab-badge {
  padding: 2px 6px;
  background: $accent-1;
  color: $foreground;
  font-size: 10px;
  font-weight: 800;
  border-radius: $radius-full;
  min-width: 18px;
  text-align: center;
}

.tab-indicator {
  position: absolute;
  bottom: 0;
  height: 4px;
  background: var(--active-color);
  border-radius: 2px;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
  box-shadow: 0 0 10px var(--active-color), 0 0 20px var(--active-color);
}

.tabs-content {
  padding: $space-4;
}

@keyframes bounce-subtle {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.2); }
}
</style>
