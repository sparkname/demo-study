<template>
  <div class="publish-page">
    <!-- Background -->
    <div class="page-backdrop"></div>
    <div class="pattern-overlay"></div>
    
    <!-- Floating Decorations -->
    <FloatingDecorations :count="6" :seed="777" />

    <!-- Header -->
    <MaxHeader 
      title="发布任务" 
      show-back 
      color="pink"
      @back="goBack"
    />

    <!-- Form Container -->
    <div class="form-container">
      <!-- Smart Input Section -->
      <section class="smart-section">
        <div class="section-header">
          <span class="header-icon animate-wiggle">🪄</span>
          <span class="header-title">智能识别</span>
        </div>
        <div class="smart-input-wrapper">
          <MaxInput
            v-model="smartText"
            type="textarea"
            placeholder="粘贴快递信息，自动识别填充&#10;例如：韵达快递 取件码 8-8-808"
            color="cyan"
            @blur="parseSmartText"
          />
        </div>
      </section>

      <!-- Category Section -->
      <section class="category-section">
        <div class="section-header">
          <span class="header-icon">📦</span>
          <span class="header-title">任务类型</span>
        </div>
        <div class="category-grid">
          <button
            v-for="(cat, index) in categories"
            :key="cat.value"
            :class="['category-item', { 'category-item--active': formData.category === cat.value }]"
            :style="{ '--cat-color': catColors[index % catColors.length] }"
            @click="formData.category = cat.value"
          >
            <span class="cat-icon">{{ cat.icon }}</span>
            <span class="cat-name">{{ cat.name }}</span>
          </button>
        </div>
      </section>

      <!-- Title Input -->
      <section class="input-section">
        <MaxInput
          v-model="formData.title"
          label="任务标题"
          placeholder="简要描述任务内容"
          prefix-icon="✏️"
          color="pink"
          :maxlength="30"
          show-count
          required
        />
      </section>

      <!-- Description Input -->
      <section class="input-section">
        <MaxInput
          v-model="formData.description"
          type="textarea"
          label="详细描述"
          placeholder="填写详细说明，如取件码、楼层、特殊要求等"
          color="purple"
          :maxlength="200"
          show-count
        />
      </section>

      <!-- Image Upload -->
      <section class="upload-section">
        <div class="section-header">
          <span class="header-icon">📸</span>
          <span class="header-title">添加图片</span>
          <span class="header-hint">（选填，最多3张）</span>
        </div>
        <div class="upload-grid">
          <div 
            v-for="(file, index) in fileList" 
            :key="index"
            class="upload-item"
          >
            <img :src="file.url || file.content" alt="" />
            <button class="upload-delete" @click="removeFile(index)">✕</button>
            <div v-if="file.status === 'uploading'" class="upload-progress">
              <span>{{ file.progress }}%</span>
            </div>
          </div>
          <label v-if="fileList.length < 3" class="upload-add">
            <input type="file" accept="image/*" @change="handleFileSelect" hidden />
            <span class="add-icon">+</span>
            <span class="add-text">添加</span>
          </label>
        </div>
      </section>

      <!-- Location Section -->
      <section class="location-section">
        <div class="section-header">
          <span class="header-icon">📍</span>
          <span class="header-title">任务地点</span>
        </div>
        <div class="location-inputs">
          <button class="location-btn" @click="selectLocation('start')">
            <span class="loc-label">起点</span>
            <span class="loc-value">{{ formData.startPoint.name || '点击选择取件地点' }}</span>
            <span class="loc-arrow">→</span>
          </button>
          <button class="location-btn" @click="selectLocation('end')">
            <span class="loc-label">终点</span>
            <span class="loc-value">{{ formData.endPoint.name || '点击选择送达地点' }}</span>
            <span class="loc-arrow">→</span>
          </button>
        </div>
      </section>

      <!-- Bounty Section -->
      <section class="bounty-section">
        <div class="section-header">
          <span class="header-icon animate-float">💰</span>
          <span class="header-title">设置赏金</span>
          <button class="ai-btn" @click="getAiPriceSuggestion" :disabled="aiPricingLoading">
            <span v-if="aiPricingLoading">⏳</span>
            <span v-else>🤖 智能定价</span>
          </button>
        </div>
        
        <!-- AI Suggestion -->
        <div v-if="aiPriceSuggestion" class="ai-suggestion">
          <div class="suggestion-header">
            <span class="suggestion-icon">💡</span>
            <span class="suggestion-title">AI 建议价格</span>
          </div>
          <div class="suggestion-range">
            ¥{{ aiPriceSuggestion.suggestedMin }} - ¥{{ aiPriceSuggestion.suggestedMax }}
          </div>
          <div class="suggestion-factors">
            <MaxBadge 
              v-for="f in aiPriceSuggestion.factors" 
              :key="f" 
              color="purple" 
              size="sm"
              variant="outline"
            >
              {{ f }}
            </MaxBadge>
          </div>
          <p class="suggestion-tip">{{ aiPriceSuggestion.tips }}</p>
          <MaxButton 
            size="sm" 
            color="purple"
            @click="formData.bounty = aiPriceSuggestion.suggestedPrice"
          >
            使用建议价格 ¥{{ aiPriceSuggestion.suggestedPrice }}
          </MaxButton>
        </div>
        
        <!-- Bounty Input -->
        <div class="bounty-input-wrapper">
          <span class="currency">¥</span>
          <input 
            v-model.number="formData.bounty" 
            type="number" 
            class="bounty-input"
            placeholder="0"
            min="1"
            max="100"
          />
        </div>
        
        <!-- Quick Amounts -->
        <div class="quick-amounts">
          <button 
            v-for="amount in quickAmounts"
            :key="amount"
            :class="['quick-btn', { 'quick-btn--active': formData.bounty === amount }]"
            @click="formData.bounty = amount"
          >
            ¥{{ amount }}
          </button>
        </div>
        
        <!-- Slider -->
        <div class="bounty-slider">
          <input 
            type="range" 
            v-model.number="formData.bounty"
            min="1"
            max="50"
            class="slider-input"
          />
          <div class="slider-labels">
            <span>¥1</span>
            <span>¥50</span>
          </div>
        </div>
      </section>

      <!-- Tags Section -->
      <section class="tags-section">
        <div class="section-header">
          <span class="header-icon">🏷️</span>
          <span class="header-title">添加标签</span>
        </div>
        <div class="tags-grid">
          <button
            v-for="(tag, index) in availableTags"
            :key="tag"
            :class="['tag-btn', { 'tag-btn--active': formData.tags.includes(tag) }]"
            :style="{ '--tag-color': tagColors[index % tagColors.length] }"
            @click="toggleTag(tag)"
          >
            {{ tag }}
          </button>
        </div>
      </section>

      <!-- Expire Time -->
      <section class="time-section">
        <button class="time-btn" @click="showTimePicker = true">
          <span class="time-icon">⏰</span>
          <span class="time-label">截止时间</span>
          <span class="time-value">{{ expireTimeText }}</span>
          <span class="time-arrow">→</span>
        </button>
      </section>
    </div>

    <!-- Submit Bar -->
    <div class="submit-bar">
      <div class="submit-total">
        <span class="total-label">支付金额</span>
        <span class="total-amount">
          <span class="total-currency">¥</span>
          <span class="total-value">{{ formData.bounty || 0 }}</span>
        </span>
      </div>
      <MaxButton 
        :loading="submitting"
        :disabled="!canSubmit"
        @click="handleSubmit"
      >
        发布任务
      </MaxButton>
    </div>

    <!-- Time Picker Popup -->
    <MaxPopup v-model="showTimePicker" title="选择截止时间" position="bottom">
      <div class="time-options">
        <button
          v-for="hour in timeOptions"
          :key="hour"
          :class="['time-option', { 'time-option--active': selectedHours === hour }]"
          @click="selectTime(hour)"
        >
          {{ hour }}小时后
        </button>
      </div>
    </MaxPopup>

    <!-- Location Picker Popup -->
    <MaxPopup v-model="showLocationPicker" :title="locationPickerTitle" position="bottom">
      <div class="location-list">
        <button
          v-for="loc in commonLocations"
          :key="loc.name"
          class="location-option"
          @click="onLocationSelect(loc)"
        >
          <span class="loc-icon">📍</span>
          <div class="loc-info">
            <span class="loc-name">{{ loc.name }}</span>
            <span class="loc-address">{{ loc.address }}</span>
          </div>
        </button>
      </div>
    </MaxPopup>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { taskApi } from '@/api/task'
import { uploadApi } from '@/api/upload'
import { parseTask, suggestPricing } from '@/api/ai'
import { MaxHeader, MaxInput, MaxButton, MaxBadge, MaxPopup, FloatingDecorations, showMaxToast, showMaxConfirm } from '@/components/ui'
import dayjs from 'dayjs'

const router = useRouter()
const userStore = useUserStore()

// Colors
const catColors = ['#FF3AF2', '#00F5D4', '#FFE600', '#FF6B35', '#7B2FFF']
const tagColors = ['#FF3AF2', '#00F5D4', '#FFE600', '#FF6B35', '#7B2FFF']

// Form data
const formData = reactive({
  title: '',
  description: '',
  category: 'EXPRESS',
  bounty: 5,
  startPoint: { name: '', address: '', latitude: 0, longitude: 0 },
  endPoint: { name: '', address: '', latitude: 0, longitude: 0 },
  images: [],
  tags: [],
  expireTime: new Date(Date.now() + 4 * 60 * 60 * 1000)
})

// State
const smartText = ref('')
const fileList = ref([])
const submitting = ref(false)
const showTimePicker = ref(false)
const showLocationPicker = ref(false)
const aiPricingLoading = ref(false)
const aiPriceSuggestion = ref(null)
const currentLocationField = ref('start')
const selectedHours = ref(4)

// Categories
const categories = [
  { value: 'EXPRESS', name: '快递代取', icon: '📦' },
  { value: 'FOOD', name: '代买食堂', icon: '☕️' },
  { value: 'ERRAND', name: '跑腿', icon: '🏃' },
  { value: 'PRINT', name: '打印文件', icon: '🖨️' },
  { value: 'OTHER', name: '其他', icon: '📋' }
]

const quickAmounts = [3, 5, 8, 10, 15]

const availableTags = [
  '#急单', '#女寝需送上楼', '#男寝可送上楼', '#楼下即可',
  '#需跑楼梯', '#大件', '#易碎', '#时间灵活'
]

const commonLocations = [
  { name: '菜鸟驿站(紫荆店)', address: '紫荆公寓11号楼东侧', latitude: 39.999, longitude: 116.326 },
  { name: '丰巢快递柜', address: '学研大厦A座一层', latitude: 39.998, longitude: 116.327 },
  { name: '顺丰快递点', address: '校园服务中心一楼', latitude: 39.997, longitude: 116.328 },
  { name: '学生食堂', address: '紫荆园餐厅', latitude: 39.996, longitude: 116.329 },
  { name: '图书馆', address: '主楼西侧', latitude: 39.995, longitude: 116.330 }
]

const timeOptions = [1, 2, 3, 4, 6, 8, 12, 24]

// Computed
const canSubmit = computed(() => {
  return formData.title && formData.bounty >= 1 && formData.startPoint.name && formData.endPoint.name
})

const expireTimeText = computed(() => {
  return dayjs(formData.expireTime).format('MM-DD HH:mm')
})

const locationPickerTitle = computed(() => {
  return currentLocationField.value === 'start' ? '选择起点' : '选择终点'
})

// Smart parsing
async function parseSmartText() {
  if (!smartText.value) return
  
  const text = smartText.value
  const expressCompanies = ['韵达', '顺丰', '中通', '圆通', '申通', '极兔', '京东']
  const foundCompany = expressCompanies.find(c => text.includes(c))
  const codeMatch = text.match(/[取件码|取货码|提货码]?\s*[:：]?\s*(\d[-\d]+)/i)
  
  if (foundCompany || codeMatch) {
    formData.category = 'EXPRESS'
    let title = ''
    if (foundCompany) title += `${foundCompany}快递`
    if (codeMatch) title += ` ${codeMatch[1]}`
    formData.title = title.trim() || formData.title
    formData.description = text
    showMaxToast({ message: '已智能识别填充', type: 'success' })
    return
  }
  
  try {
    const res = await parseTask(text)
    if (res.success) {
      formData.title = res.title || formData.title
      formData.description = res.description || text
      formData.category = res.category || formData.category
      if (res.location) {
        formData.endPoint.name = res.location
      }
      showMaxToast({ message: `🤖 AI识别成功`, type: 'success' })
    }
  } catch (e) {
    console.log('AI解析失败，使用本地识别')
  }
}

// AI pricing
async function getAiPriceSuggestion() {
  if (!formData.description && !formData.title) {
    showMaxToast({ message: '请先填写任务描述', type: 'warning' })
    return
  }
  
  aiPricingLoading.value = true
  aiPriceSuggestion.value = null
  
  try {
    const res = await suggestPricing({
      description: formData.description || formData.title,
      startPoint: formData.startPoint.latitude ? formData.startPoint : null,
      endPoint: formData.endPoint.latitude ? formData.endPoint : null,
      category: formData.category
    })
    
    if (res.success) {
      aiPriceSuggestion.value = res
      showMaxToast({ message: '定价建议已生成', type: 'success' })
    } else {
      showMaxToast({ message: res.message || '获取定价建议失败', type: 'error' })
    }
  } catch (e) {
    showMaxToast({ message: 'AI 服务暂时不可用', type: 'error' })
  } finally {
    aiPricingLoading.value = false
  }
}

// File upload
async function handleFileSelect(e) {
  const file = e.target.files[0]
  if (!file) return
  
  if (file.size > 5 * 1024 * 1024) {
    showMaxToast({ message: '图片大小不能超过5MB', type: 'warning' })
    return
  }
  
  const fileObj = {
    file,
    content: URL.createObjectURL(file),
    status: 'uploading',
    progress: 0
  }
  
  fileList.value.push(fileObj)
  
  try {
    const res = await uploadApi.uploadImage(file, 'TASK', (progress) => {
      fileObj.progress = progress
    })
    
    if (res.code === 200 && res.data?.url) {
      fileObj.status = 'done'
      fileObj.url = res.data.url
      formData.images.push(res.data.url)
    } else {
      fileObj.status = 'failed'
      showMaxToast({ message: res.msg || '上传失败', type: 'error' })
    }
  } catch (error) {
    fileObj.status = 'failed'
    showMaxToast({ message: '图片上传失败', type: 'error' })
  }
  
  e.target.value = ''
}

function removeFile(index) {
  const file = fileList.value[index]
  if (file.url) {
    const imgIndex = formData.images.indexOf(file.url)
    if (imgIndex > -1) {
      formData.images.splice(imgIndex, 1)
    }
  }
  fileList.value.splice(index, 1)
}

// Location
function selectLocation(field) {
  currentLocationField.value = field
  showLocationPicker.value = true
}

function onLocationSelect(loc) {
  const target = currentLocationField.value === 'start' ? formData.startPoint : formData.endPoint
  target.name = loc.name
  target.address = loc.address
  target.latitude = loc.latitude
  target.longitude = loc.longitude
  showLocationPicker.value = false
}

// Tags
function toggleTag(tag) {
  const index = formData.tags.indexOf(tag)
  if (index > -1) {
    formData.tags.splice(index, 1)
  } else {
    if (formData.tags.length < 3) {
      formData.tags.push(tag)
    } else {
      showMaxToast({ message: '最多选择3个标签', type: 'warning' })
    }
  }
}

// Time
function selectTime(hours) {
  selectedHours.value = hours
  formData.expireTime = new Date(Date.now() + hours * 60 * 60 * 1000)
  showTimePicker.value = false
}

// Submit
async function handleSubmit() {
  if (!canSubmit.value) return
  
  const confirmed = await showMaxConfirm({
    title: '确认发布',
    message: `确定发布任务并支付 ¥${formData.bounty} 赏金吗？`
  })
  
  if (!confirmed) return
  
  submitting.value = true
  
  try {
    const locationString = formData.startPoint.name && formData.endPoint.name 
      ? `${formData.startPoint.name} → ${formData.endPoint.name}`
      : formData.startPoint.name || formData.endPoint.name || ''
    
    const publishData = {
      title: formData.title,
      description: formData.description,
      category: formData.category,
      bounty: formData.bounty,
      location: locationString,
      startPoint: formData.startPoint,
      endPoint: formData.endPoint,
      images: formData.images,
      tags: formData.tags,
      expireTime: dayjs(formData.expireTime).format('YYYY-MM-DDTHH:mm:ss')
    }
    
    const res = await taskApi.publish(publishData)

    if (res.code === 200) {
      showMaxToast({ message: '发布成功！', type: 'success' })
      await userStore.fetchUserInfo()
      
      setTimeout(() => {
        const targetId = res.data?.taskId || res.data?.id || (typeof res.data === 'object' ? null : res.data)
        if (targetId) {
          router.replace(`/task/${targetId}`)
        } else {
          router.replace('/')
        }
      }, 1500)
    } else {
      const errorMsg = res.msg || res.message || '发布失败'
      showMaxToast({ message: errorMsg, type: 'error' })
      
      if (errorMsg.includes('余额不足')) {
        const goWallet = await showMaxConfirm({
          title: '余额不足',
          message: '您的钱包余额不足，是否前往充值？'
        })
        if (goWallet) {
          router.push('/wallet')
        }
      }
    }
  } catch (error) {
    showMaxToast({ message: '网络错误，请重试', type: 'error' })
  } finally {
    submitting.value = false
  }
}

function goBack() {
  router.back()
}
</script>

<style lang="scss" scoped>
.publish-page {
  min-height: 100vh;
  padding-bottom: 120px;
  position: relative;
}

// Background
.page-backdrop {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background:
    radial-gradient(ellipse at 10% 20%, rgba($accent-1, 0.1) 0%, transparent 40%),
    radial-gradient(ellipse at 90% 80%, rgba($accent-2, 0.1) 0%, transparent 40%),
    $void;
  z-index: -2;
}

.pattern-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  @include pattern-dots($accent-5, 30px);
  opacity: 0.15;
  pointer-events: none;
  z-index: -1;
}

// Form Container
.form-container {
  padding: $space-4;
  display: flex;
  flex-direction: column;
  gap: $space-6;
}

// Section Header
.section-header {
  display: flex;
  align-items: center;
  gap: $space-2;
  margin-bottom: $space-3;

  .header-icon {
    font-size: $text-xl;
  }

  .header-title {
    font-family: $font-heading;
    font-size: $text-base;
    font-weight: 700;
    text-transform: uppercase;
    color: $foreground;
  }

  .header-hint {
    font-size: $text-xs;
    color: rgba($foreground, 0.5);
  }
}

// Smart Section
.smart-section {
  background: rgba($accent-2, 0.1);
  border: 3px dashed $accent-2;
  border-radius: $radius-2xl;
  padding: $space-5;
}

// Category Section
.category-grid {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: $space-2;
}

.category-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: $space-2;
  padding: $space-3;
  background: rgba($void-light, 0.8);
  border: 3px solid transparent;
  border-radius: $radius-xl;
  cursor: pointer;
  transition: all 0.2s ease;

  .cat-icon {
    font-size: $text-2xl;
  }

  .cat-name {
    font-size: 10px;
    font-weight: 600;
    color: rgba($foreground, 0.7);
    text-align: center;
  }

  &:hover {
    border-color: var(--cat-color);
  }

  &--active {
    border-color: var(--cat-color);
    background: rgba(var(--cat-color), 0.15);

    .cat-name {
      color: var(--cat-color);
    }
  }
}

// Input Section
.input-section {
  // Using MaxInput component
}

// Upload Section
.upload-grid {
  display: flex;
  flex-wrap: wrap;
  gap: $space-3;
}

.upload-item {
  position: relative;
  width: 80px;
  height: 80px;
  border-radius: $radius-lg;
  overflow: hidden;
  border: 3px solid $accent-1;

  img {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }

  .upload-delete {
    position: absolute;
    top: 4px;
    right: 4px;
    width: 20px;
    height: 20px;
    background: $accent-1;
    border: none;
    border-radius: 50%;
    color: $foreground;
    font-size: 10px;
    cursor: pointer;
  }

  .upload-progress {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: rgba($void, 0.7);
    display: flex;
    align-items: center;
    justify-content: center;
    color: $foreground;
    font-size: $text-xs;
    font-weight: 700;
  }
}

.upload-add {
  width: 80px;
  height: 80px;
  border: 3px dashed rgba($foreground, 0.3);
  border-radius: $radius-lg;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: $space-1;
  cursor: pointer;
  transition: all 0.2s ease;

  .add-icon {
    font-size: $text-2xl;
    color: rgba($foreground, 0.5);
  }

  .add-text {
    font-size: $text-xs;
    color: rgba($foreground, 0.5);
  }

  &:hover {
    border-color: $accent-2;
    .add-icon, .add-text {
      color: $accent-2;
    }
  }
}

// Location Section
.location-inputs {
  display: flex;
  flex-direction: column;
  gap: $space-3;
}

.location-btn {
  display: flex;
  align-items: center;
  gap: $space-3;
  padding: $space-4;
  background: rgba($void-light, 0.8);
  border: 3px solid rgba($foreground, 0.2);
  border-radius: $radius-xl;
  cursor: pointer;
  transition: all 0.2s ease;

  .loc-label {
    font-family: $font-heading;
    font-size: $text-sm;
    font-weight: 700;
    color: $accent-2;
    min-width: 40px;
  }

  .loc-value {
    flex: 1;
    font-size: $text-sm;
    color: rgba($foreground, 0.7);
    text-align: left;
  }

  .loc-arrow {
    color: rgba($foreground, 0.4);
  }

  &:hover {
    border-color: $accent-2;
  }
}

// Bounty Section
.bounty-section {
  background: rgba($void-light, 0.6);
  border: 3px solid $accent-3;
  border-radius: $radius-2xl;
  padding: $space-5;

  .section-header {
    justify-content: space-between;
  }
}

.ai-btn {
  padding: $space-2 $space-3;
  background: $gradient-neon;
  border: 2px solid $accent-5;
  border-radius: $radius-full;
  font-size: $text-xs;
  font-weight: 700;
  color: $foreground;
  cursor: pointer;
  transition: all 0.2s ease;

  &:disabled {
    opacity: 0.6;
  }

  &:hover:not(:disabled) {
    transform: scale(1.05);
  }
}

.ai-suggestion {
  background: rgba($accent-5, 0.1);
  border: 2px solid $accent-5;
  border-radius: $radius-xl;
  padding: $space-4;
  margin-bottom: $space-4;

  .suggestion-header {
    display: flex;
    align-items: center;
    gap: $space-2;
    margin-bottom: $space-2;

    .suggestion-icon { font-size: $text-lg; }
    .suggestion-title {
      font-family: $font-heading;
      font-weight: 700;
      color: $accent-5;
    }
  }

  .suggestion-range {
    font-family: $font-heading;
    font-size: $text-2xl;
    font-weight: 800;
    color: $foreground;
    margin-bottom: $space-2;
  }

  .suggestion-factors {
    display: flex;
    flex-wrap: wrap;
    gap: $space-2;
    margin-bottom: $space-2;
  }

  .suggestion-tip {
    font-size: $text-sm;
    color: rgba($foreground, 0.6);
    margin: 0 0 $space-3;
  }
}

.bounty-input-wrapper {
  display: flex;
  align-items: center;
  gap: $space-2;
  margin-bottom: $space-4;

  .currency {
    font-family: $font-heading;
    font-size: $text-3xl;
    font-weight: 800;
    color: $accent-3;
  }

  .bounty-input {
    flex: 1;
    background: transparent;
    border: none;
    font-family: $font-heading;
    font-size: $text-4xl;
    font-weight: 800;
    color: $foreground;
    text-align: center;
    outline: none;

    &::placeholder {
      color: rgba($foreground, 0.3);
    }
  }
}

.quick-amounts {
  display: flex;
  gap: $space-2;
  margin-bottom: $space-4;
}

.quick-btn {
  flex: 1;
  padding: $space-2;
  background: transparent;
  border: 2px solid rgba($foreground, 0.2);
  border-radius: $radius-lg;
  font-family: $font-heading;
  font-size: $text-sm;
  font-weight: 700;
  color: rgba($foreground, 0.6);
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    border-color: $accent-3;
    color: $accent-3;
  }

  &--active {
    border-color: $accent-3;
    background: rgba($accent-3, 0.2);
    color: $accent-3;
  }
}

.bounty-slider {
  .slider-input {
    width: 100%;
    height: 8px;
    appearance: none;
    background: rgba($foreground, 0.2);
    border-radius: 4px;
    outline: none;
    margin-bottom: $space-2;

    &::-webkit-slider-thumb {
      appearance: none;
      width: 24px;
      height: 24px;
      background: $accent-3;
      border-radius: 50%;
      cursor: pointer;
      box-shadow: 0 0 10px $accent-3;
    }
  }

  .slider-labels {
    display: flex;
    justify-content: space-between;
    font-size: $text-xs;
    color: rgba($foreground, 0.5);
  }
}

// Tags Section
.tags-grid {
  display: flex;
  flex-wrap: wrap;
  gap: $space-2;
}

.tag-btn {
  padding: $space-2 $space-3;
  background: transparent;
  border: 2px solid rgba($foreground, 0.2);
  border-radius: $radius-full;
  font-size: $text-sm;
  font-weight: 600;
  color: rgba($foreground, 0.6);
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    border-color: var(--tag-color);
    color: var(--tag-color);
  }

  &--active {
    border-color: var(--tag-color);
    background: rgba(var(--tag-color), 0.2);
    color: var(--tag-color);
  }
}

// Time Section
.time-btn {
  display: flex;
  align-items: center;
  gap: $space-3;
  width: 100%;
  padding: $space-4;
  background: rgba($void-light, 0.8);
  border: 3px solid $accent-4;
  border-radius: $radius-xl;
  cursor: pointer;
  transition: all 0.2s ease;

  .time-icon { font-size: $text-xl; }
  .time-label {
    font-family: $font-heading;
    font-weight: 700;
    color: $foreground;
  }
  .time-value {
    flex: 1;
    text-align: right;
    color: $accent-4;
    font-weight: 600;
  }
  .time-arrow { color: rgba($foreground, 0.4); }

  &:hover {
    transform: translateX(4px);
  }
}

// Time Options
.time-options {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: $space-3;
  padding: $space-4 0;
}

.time-option {
  padding: $space-4;
  background: rgba($void, 0.5);
  border: 2px solid rgba($foreground, 0.2);
  border-radius: $radius-xl;
  font-family: $font-heading;
  font-weight: 700;
  color: $foreground;
  cursor: pointer;
  transition: all 0.2s ease;

  &:hover {
    border-color: $accent-4;
  }

  &--active {
    border-color: $accent-4;
    background: rgba($accent-4, 0.2);
    color: $accent-4;
  }
}

// Location List
.location-list {
  display: flex;
  flex-direction: column;
  gap: $space-2;
  padding: $space-4 0;
}

.location-option {
  display: flex;
  align-items: center;
  gap: $space-3;
  padding: $space-4;
  background: rgba($void, 0.5);
  border: 2px solid transparent;
  border-radius: $radius-xl;
  cursor: pointer;
  transition: all 0.2s ease;
  text-align: left;

  .loc-icon { font-size: $text-xl; }

  .loc-info {
    display: flex;
    flex-direction: column;
  }

  .loc-name {
    font-family: $font-heading;
    font-weight: 700;
    color: $foreground;
  }

  .loc-address {
    font-size: $text-xs;
    color: rgba($foreground, 0.5);
  }

  &:hover {
    border-color: $accent-2;
    background: rgba($accent-2, 0.1);
  }
}

// Submit Bar
.submit-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  align-items: center;
  gap: $space-4;
  padding: $space-4 $space-4;
  padding-bottom: calc($space-4 + env(safe-area-inset-bottom));
  background: rgba($void-light, 0.95);
  backdrop-filter: blur(20px);
  border-top: $border-base solid $accent-1;
  z-index: 100;
}

.submit-total {
  display: flex;
  flex-direction: column;

  .total-label {
    font-size: $text-xs;
    color: rgba($foreground, 0.6);
  }

  .total-amount {
    display: flex;
    align-items: baseline;
  }

  .total-currency {
    font-size: $text-sm;
    color: $accent-3;
  }

  .total-value {
    font-family: $font-heading;
    font-size: $text-2xl;
    font-weight: 800;
    color: $accent-3;
  }
}
</style>
