<template>
  <div class="publish-page">
    <van-nav-bar
      title="发布任务"
      left-arrow
      @click-left="goBack"
    />
    
    <div class="form-container">
      <!-- 智能识别框 -->
      <div class="smart-input-section">
        <div class="section-title">
          <span class="icon">🪄</span>
          <span>智能识别</span>
        </div>
        <van-field
          v-model="smartText"
          type="textarea"
          placeholder="粘贴快递信息，自动识别填充&#10;例如：韵达快递 取件码 8-8-808"
          rows="2"
          autosize
          @blur="parseSmartText"
        />
      </div>

      <!-- 任务类型 -->
      <div class="category-section">
        <div class="section-title">任务类型</div>
        <div class="category-grid">
          <div 
            v-for="cat in categories"
            :key="cat.value"
            :class="['category-item', { active: formData.category === cat.value }]"
            @click="formData.category = cat.value"
          >
            <span class="icon">{{ cat.icon }}</span>
            <span class="name">{{ cat.name }}</span>
          </div>
        </div>
      </div>

      <!-- 任务标题 -->
      <van-cell-group inset>
        <van-field
          v-model="formData.title"
          label="标题"
          placeholder="简要描述任务内容"
          maxlength="30"
          show-word-limit
          :rules="[{ required: true, message: '请填写任务标题' }]"
        />
      </van-cell-group>

      <!-- 任务描述 -->
      <van-cell-group inset class="mt-md">
        <van-field
          v-model="formData.description"
          label="详情"
          type="textarea"
          placeholder="填写详细说明，如取件码、楼层、特殊要求等"
          rows="3"
          autosize
          maxlength="200"
          show-word-limit
        />
      </van-cell-group>

      <!-- 图片上传 -->
      <div class="upload-section">
        <div class="section-title">
          <span>添加图片</span>
          <span class="hint">（选填，最多3张）</span>
        </div>
        <van-uploader
          v-model="fileList"
          :max-count="3"
          :after-read="afterRead"
          :before-read="beforeRead"
          preview-size="80"
          @delete="onDelete"
        >
          <template #preview-cover="{ file }">
            <div v-if="file.status === 'uploading'" class="upload-progress">
              <van-loading type="spinner" size="20" />
              <span>{{ file.progress }}%</span>
            </div>
          </template>
        </van-uploader>
      </div>

      <!-- 地点选择 -->
      <van-cell-group inset class="mt-md">
        <van-field
          v-model="formData.startPoint.name"
          label="起点"
          placeholder="点击选择取件地点"
          readonly
          is-link
          @click="selectLocation('start')"
        />
        <van-field
          v-model="formData.endPoint.name"
          label="终点"
          placeholder="点击选择送达地点"
          readonly
          is-link
          @click="selectLocation('end')"
        />
      </van-cell-group>

      <!-- 赏金设置 -->
      <div class="bounty-section">
        <div class="section-title">
          <span>💰 设置赏金</span>
          <button class="ai-btn" @click="getAiPriceSuggestion" :disabled="aiPricingLoading">
            <span v-if="aiPricingLoading">⏳</span>
            <span v-else>🤖 智能定价</span>
          </button>
        </div>
        <!-- AI 定价建议提示 -->
        <div v-if="aiPriceSuggestion" class="ai-price-suggestion">
          <div class="suggestion-header">
            <span class="icon">💡</span>
            <span>AI 建议价格</span>
          </div>
          <div class="suggestion-range">
            ¥{{ aiPriceSuggestion.suggestedMin }} - ¥{{ aiPriceSuggestion.suggestedMax }}
          </div>
          <div class="suggestion-factors">
            <span v-for="f in aiPriceSuggestion.factors" :key="f" class="factor-tag">{{ f }}</span>
          </div>
          <p class="suggestion-tip">{{ aiPriceSuggestion.tips }}</p>
          <button class="use-suggestion-btn" @click="formData.bounty = aiPriceSuggestion.suggestedPrice">
            使用建议价格 ¥{{ aiPriceSuggestion.suggestedPrice }}
          </button>
        </div>
        <div class="bounty-input">
          <span class="currency">¥</span>
          <input 
            v-model.number="formData.bounty" 
            type="number" 
            placeholder="0.0"
            min="1"
            max="100"
          />
        </div>
        <div class="quick-bounty">
          <button 
            v-for="amount in quickAmounts"
            :key="amount"
            :class="['quick-btn', { active: formData.bounty === amount }]"
            @click="formData.bounty = amount"
          >
            ¥{{ amount }}
          </button>
        </div>
        <van-slider 
          v-model="formData.bounty" 
          :min="1" 
          :max="50"
          active-color="#FF5722"
          class="bounty-slider"
        >
          <template #button>
            <div class="slider-btn">{{ formData.bounty }}</div>
          </template>
        </van-slider>
      </div>

      <!-- 标签选择 -->
      <div class="tags-section">
        <div class="section-title">添加标签</div>
        <div class="tags-grid">
          <span 
            v-for="tag in availableTags"
            :key="tag"
            :class="['tag-item', { active: formData.tags.includes(tag) }]"
            @click="toggleTag(tag)"
          >
            {{ tag }}
          </span>
        </div>
      </div>

      <!-- 截止时间 -->
      <van-cell-group inset class="mt-md">
        <van-field
          v-model="expireTimeText"
          label="截止时间"
          placeholder="选择任务截止时间"
          readonly
          is-link
          @click="showTimePicker = true"
        />
      </van-cell-group>
    </div>

    <!-- 底部提交按钮 -->
    <div class="submit-bar safe-area-bottom">
      <div class="total">
        <span class="label">支付金额</span>
        <span class="amount">
          <span class="currency">¥</span>
          <span class="value">{{ formData.bounty || 0 }}</span>
        </span>
      </div>
      <van-button 
        type="primary" 
        round 
        :loading="submitting"
        :disabled="!canSubmit"
        @click="handleSubmit"
      >
        发布任务
      </van-button>
    </div>

    <!-- 时间选择器 -->
    <van-popup v-model:show="showTimePicker" position="bottom" round>
      <van-picker
        :columns="timeColumns"
        title="选择截止时间"
        @confirm="onTimeConfirm"
        @cancel="showTimePicker = false"
      />
    </van-popup>

    <!-- 地点选择弹窗 -->
    <van-action-sheet
      v-model:show="showLocationPicker"
      :title="locationPickerTitle"
    >
      <div class="location-list">
        <div 
          v-for="loc in commonLocations"
          :key="loc.name"
          class="location-item"
          @click="onLocationSelect(loc)"
        >
          <span class="icon">📍</span>
          <div class="info">
            <div class="name">{{ loc.name }}</div>
            <div class="address">{{ loc.address }}</div>
          </div>
        </div>
      </div>
    </van-action-sheet>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
// 【修复 1】引入 Vant 4 标准函数
import { showToast, showSuccessToast, showFailToast, showConfirmDialog } from 'vant'
import { useUserStore } from '@/stores/user'
import { taskApi } from '@/api/task'
import { uploadApi } from '@/api/upload'
import { parseTask, suggestPricing } from '@/api/ai'
import dayjs from 'dayjs'

const router = useRouter()
const userStore = useUserStore()

// 表单数据
const formData = reactive({
  title: '',
  description: '',
  category: 'EXPRESS',
  bounty: 5,
  startPoint: { name: '', address: '', latitude: 0, longitude: 0 },
  endPoint: { name: '', address: '', latitude: 0, longitude: 0 },
  images: [],
  tags: [],
  expireTime: new Date(Date.now() + 4 * 60 * 60 * 1000) // 默认4小时后
})

// 状态
const smartText = ref('')
const fileList = ref([])
const submitting = ref(false)
const showTimePicker = ref(false)
const showLocationPicker = ref(false)
const aiParsingLoading = ref(false)
const aiPricingLoading = ref(false)
const aiPriceSuggestion = ref(null)
const currentLocationField = ref('start')

// 任务类型
const categories = [
  { value: 'EXPRESS', name: '快递代取', icon: '📦' },
  { value: 'FOOD', name: '代买食堂', icon: '☕️' },
  { value: 'ERRAND', name: '跑腿', icon: '🏃' },
  { value: 'PRINT', name: '打印文件', icon: '🖨️' },
  { value: 'OTHER', name: '其他', icon: '📋' }
]

// 快捷金额
const quickAmounts = [3, 5, 8, 10, 15]

// 可选标签
const availableTags = [
  '#急单',
  '#女寝需送上楼',
  '#男寝可送上楼',
  '#楼下即可',
  '#需跑楼梯',
  '#大件',
  '#易碎',
  '#时间灵活'
]

// 常用地点
const commonLocations = [
  { name: '菜鸟驿站(紫荆店)', address: '紫荆公寓11号楼东侧', latitude: 39.999, longitude: 116.326 },
  { name: '丰巢快递柜', address: '学研大厦A座一层', latitude: 39.998, longitude: 116.327 },
  { name: '顺丰快递点', address: '校园服务中心一楼', latitude: 39.997, longitude: 116.328 },
  { name: '学生食堂', address: '紫荆园餐厅', latitude: 39.996, longitude: 116.329 },
  { name: '图书馆', address: '主楼西侧', latitude: 39.995, longitude: 116.330 }
]

// 时间范围
const minDate = new Date()
const maxDate = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000) // 7天内

// 时间选择器列
const timeColumns = computed(() => {
  const hours = []
  for (let i = 1; i <= 24; i++) {
    hours.push({ text: `${i}小时后`, value: i })
  }
  return hours
})

// 计算属性
const canSubmit = computed(() => {
  return formData.title && formData.bounty >= 1 && formData.startPoint.name && formData.endPoint.name
})

const expireTimeText = computed(() => {
  return dayjs(formData.expireTime).format('MM-DD HH:mm')
})

const locationPickerTitle = computed(() => {
  return currentLocationField.value === 'start' ? '选择起点' : '选择终点'
})

// 智能识别解析 - 使用 AI 服务
async function parseSmartText() {
  if (!smartText.value) return
  
  const text = smartText.value
  
  // 先尝试本地快速识别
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
    showSuccessToast('已智能识别填充')
    return
  }
  
  // 调用 AI 接口进行智能解析
  aiParsingLoading.value = true
  try {
    const res = await parseTask(text)
    if (res.success) {
      formData.title = res.title || formData.title
      formData.description = res.description || text
      formData.category = res.category || formData.category
      if (res.location) {
        formData.endPoint.name = res.location
      }
      showSuccessToast(`🤖 AI识别成功 (${res.categoryText})`)
    }
  } catch (e) {
    console.log('AI解析失败，使用本地识别')
  } finally {
    aiParsingLoading.value = false
  }
}

// 获取 AI 定价建议
async function getAiPriceSuggestion() {
  if (!formData.description && !formData.title) {
    showToast('请先填写任务描述')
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
      showSuccessToast('定价建议已生成')
    } else {
      showToast(res.message || '获取定价建议失败')
    }
  } catch (e) {
    showToast('AI 服务暂时不可用')
  } finally {
    aiPricingLoading.value = false
  }
}

// 图片上传前校验
function beforeRead(file) {
  if (file.size > 5 * 1024 * 1024) {
    showToast('图片大小不能超过5MB') // 【修复 3】
    return false
  }
  return true
}

// 图片上传
async function afterRead(file) {
  file.status = 'uploading'
  file.progress = 0
  
  console.log('📷 开始上传图片:', file.file.name)
  
  try {
    const res = await uploadApi.uploadImage(file.file, 'TASK', (progress) => {
      file.progress = progress
    })
    
    console.log('📷 上传响应:', res)
    
    if (res.code === 200 && res.data?.url) {
      file.status = 'done'
      file.url = res.data.url
      formData.images.push(res.data.url)
      console.log('✅ 图片上传成功:', res.data.url)
      console.log('   当前图片列表:', formData.images)
    } else {
      file.status = 'failed'
      const errorMsg = res.msg || res.message || '上传失败'
      console.error('❌ 图片上传失败:', errorMsg)
      showFailToast(errorMsg)
    }
  } catch (error) {
    file.status = 'failed'
    console.error('❌ 图片上传异常:', error)
    showFailToast('图片上传失败，请检查网络或MinIO服务')
  }
}

// 删除图片
function onDelete(file) {
  const index = formData.images.indexOf(file.url)
  if (index > -1) {
    formData.images.splice(index, 1)
  }
}

// 选择地点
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

// 切换标签
function toggleTag(tag) {
  const index = formData.tags.indexOf(tag)
  if (index > -1) {
    formData.tags.splice(index, 1)
  } else {
    if (formData.tags.length < 3) {
      formData.tags.push(tag)
    } else {
      showToast('最多选择3个标签') // 【修复 6】
    }
  }
}

// 时间选择确认
function onTimeConfirm({ selectedOptions }) {
  const hours = selectedOptions[0]?.value || 4
  formData.expireTime = new Date(Date.now() + hours * 60 * 60 * 1000)
  showTimePicker.value = false
}

// 提交发布
async function handleSubmit() {
  if (!canSubmit.value) return
  
  // 确认发布
  try {
    await showConfirmDialog({
      title: '确认发布',
      message: `确定发布任务并支付 ¥${formData.bounty} 赏金吗？`,
      confirmButtonText: '确认发布',
      confirmButtonColor: '#FF5722'
    })
  } catch {
    return
  }
  
  submitting.value = true
  
  try {
    // 格式化地点信息为后端期望的字符串格式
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
    
    // 调试日志：查看发送的数据
    console.log('📤 发布任务数据:', publishData)
    console.log('   - 图片列表:', formData.images)
    
    const res = await taskApi.publish(publishData)

    if (res.code === 200) {
      // --- 成功逻辑 ---
      showSuccessToast('发布成功！')
      
      // 🔑 关键修复：发布成功后刷新用户信息（更新余额）
      await userStore.fetchUserInfo()
      
      setTimeout(() => {
        // 兼容处理：有的后端返 id，有的返 taskId，有的直接返数字
        const targetId = res.data?.taskId || res.data?.id || (typeof res.data === 'object' ? null : res.data);
        
        if (targetId) {
           router.replace(`/task/${targetId}`)
        } else {
           router.replace('/')
        }
      }, 1500)

    } else {
      // --- ❌ 失败逻辑 (这里是关键) ---
      // 你的后端返回的是 msg，所以这里要优先取 res.msg
      const errorMsg = res.msg || res.message || '发布失败';
      showFailToast(errorMsg); 
      
      // 如果是余额不足，你可以加个判断引导去充值（可选）
      if (errorMsg.includes('余额不足')) {
        setTimeout(() => {
            showConfirmDialog({
                title: '余额不足',
                message: '您的钱包余额不足，是否前往充值？',
            }).then(() => {
                router.push('/wallet'); // 跳转去钱包页
            }).catch(() => {});
        }, 1000);
      }
    }
  } catch (error) {
    showFailToast('网络错误，请重试')
  } finally {
    submitting.value = false
}
}

// 返回
function goBack() {
  router.back()
}
</script>

<style lang="scss" scoped>
.publish-page {
  min-height: 100vh;
  background: $bg-color;
  padding-bottom: 80px;
}

.form-container {
  padding: 16px;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: $text-primary;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 6px;
  
  .icon {
    font-size: 18px;
  }
  
  .hint {
    font-weight: 400;
    color: $text-placeholder;
    font-size: 12px;
  }
}

// 智能识别框
.smart-input-section {
  background: linear-gradient(135deg, #E8F5E9 0%, #fff 100%);
  padding: 16px;
  border-radius: $radius-lg;
  margin-bottom: 16px;
  border: 1px dashed $success-color;
}

// 类型选择
.category-section {
  margin-bottom: 16px;
  
  .category-grid {
    display: grid;
    grid-template-columns: repeat(5, 1fr);
    gap: 8px;
  }
  
  .category-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    padding: 12px 8px;
    background: #fff;
    border-radius: $radius-md;
    border: 2px solid transparent;
    transition: all 0.2s;
    
    .icon {
      font-size: 24px;
      margin-bottom: 6px;
    }
    
    .name {
      font-size: 11px;
      color: $text-secondary;
    }
    
    &.active {
      border-color: $primary-color;
      background: rgba($primary-color, 0.05);
      
      .name {
        color: $primary-color;
        font-weight: 600;
      }
    }
  }
}

// 图片上传
.upload-section {
  background: #fff;
  padding: 16px;
  border-radius: $radius-lg;
  margin-top: 12px;
  
  .upload-progress {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    background: rgba(0,0,0,0.5);
    display: flex;
    flex-direction: column;
    align-items: center;
    justify-content: center;
    color: #fff;
    font-size: 12px;
  }
}

// 赏金设置
.bounty-section {
  background: #fff;
  padding: 16px;
  border-radius: $radius-lg;
  margin-top: 12px;
  
  .section-title {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }
  
  .ai-btn {
    padding: 6px 12px;
    background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
    color: white;
    border: none;
    border-radius: 14px;
    font-size: 12px;
    cursor: pointer;
    transition: all 0.2s;
    
    &:disabled {
      opacity: 0.6;
      cursor: not-allowed;
    }
    
    &:active:not(:disabled) {
      transform: scale(0.95);
    }
  }
  
  .ai-price-suggestion {
    background: linear-gradient(135deg, #667eea10 0%, #764ba210 100%);
    border: 1px solid #667eea30;
    border-radius: 12px;
    padding: 16px;
    margin: 12px 0;
    
    .suggestion-header {
      display: flex;
      align-items: center;
      gap: 6px;
      font-weight: 600;
      color: #667eea;
      margin-bottom: 8px;
      
      .icon {
        font-size: 18px;
      }
    }
    
    .suggestion-range {
      font-size: 24px;
      font-weight: 700;
      color: #333;
      margin-bottom: 8px;
    }
    
    .suggestion-factors {
      display: flex;
      flex-wrap: wrap;
      gap: 6px;
      margin-bottom: 8px;
      
      .factor-tag {
        padding: 3px 8px;
        background: white;
        border-radius: 10px;
        font-size: 11px;
        color: #666;
      }
    }
    
    .suggestion-tip {
      font-size: 12px;
      color: #888;
      margin: 0 0 12px;
    }
    
    .use-suggestion-btn {
      width: 100%;
      padding: 10px;
      background: #667eea;
      color: white;
      border: none;
      border-radius: 8px;
      font-size: 14px;
      font-weight: 600;
      cursor: pointer;
      
      &:active {
        opacity: 0.9;
      }
    }
  }
  
  .bounty-input {
    display: flex;
    align-items: center;
    justify-content: center;
    margin-bottom: 16px;
    
    .currency {
      font-size: 24px;
      color: $bounty-color;
      margin-right: 4px;
    }
    
    input {
      width: 120px;
      font-family: $font-family-number;
      font-size: 48px;
      font-weight: 700;
      color: $bounty-color;
      border: none;
      text-align: center;
      background: transparent;
      
      &::placeholder {
        color: $text-placeholder;
      }
    }
  }
  
  .quick-bounty {
    display: flex;
    justify-content: center;
    gap: 8px;
    margin-bottom: 16px;
    
    .quick-btn {
      padding: 6px 16px;
      border: 1px solid $border-color;
      border-radius: 16px;
      background: #fff;
      color: $text-secondary;
      font-size: 13px;
      cursor: pointer;
      transition: all 0.2s;
      
      &.active {
        border-color: $primary-color;
        color: $primary-color;
        background: rgba($primary-color, 0.05);
      }
    }
  }
  
  .bounty-slider {
    padding: 0 10px;
  }
  
  .slider-btn {
    width: 28px;
    height: 28px;
    background: $primary-color;
    color: #fff;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 12px;
    font-weight: 600;
    box-shadow: 0 2px 6px rgba($primary-color, 0.4);
  }
}

// 标签选择
.tags-section {
  background: #fff;
  padding: 16px;
  border-radius: $radius-lg;
  margin-top: 12px;
  
  .tags-grid {
    display: flex;
    flex-wrap: wrap;
    gap: 8px;
  }
  
  .tag-item {
    padding: 6px 12px;
    font-size: 12px;
    color: $text-secondary;
    background: $bg-color;
    border-radius: 14px;
    border: 1px solid transparent;
    transition: all 0.2s;
    
    &.active {
      color: $primary-color;
      background: rgba($primary-color, 0.1);
      border-color: $primary-color;
    }
  }
}

// 底部提交栏
.submit-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  padding-bottom: calc(12px + env(safe-area-inset-bottom, 0px));
  background: #fff;
  box-shadow: 0 -2px 10px rgba(0,0,0,0.05);
  z-index: 999;
  
  .total {
    .label {
      font-size: 12px;
      color: $text-secondary;
    }
    
    .amount {
      display: flex;
      align-items: baseline;
      
      .currency {
        font-size: 14px;
        color: $bounty-color;
      }
      
      .value {
        font-family: $font-family-number;
        font-size: 24px;
        font-weight: 700;
        color: $bounty-color;
      }
    }
  }
  
  .van-button {
    width: 140px;
    height: 44px;
  }
}

// 地点选择弹窗
.location-list {
  padding: 16px;
  max-height: 50vh;
  overflow-y: auto;
}

.location-item {
  display: flex;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid $border-color;
  
  &:last-child {
    border-bottom: none;
  }
  
  .icon {
    font-size: 20px;
    margin-right: 12px;
  }
  
  .info {
    .name {
      font-size: 15px;
      color: $text-primary;
      margin-bottom: 4px;
    }
    
    .address {
      font-size: 12px;
      color: $text-secondary;
    }
  }
}
</style>
