<template>
  <div class="create-post-page">
    <van-nav-bar 
      title="发布帖子" 
      left-arrow 
      @click-left="router.back()"
      :border="false"
    />

    <div class="form-container">
      <!-- 选择类型 -->
      <div class="form-section">
        <div class="section-title">帖子类型</div>
        <div class="type-selector">
          <div 
            v-for="type in types" 
            :key="type.value"
            class="type-option"
            :class="{ active: formData.type === type.value }"
            @click="formData.type = type.value"
          >
            <span class="type-icon">{{ type.icon }}</span>
            <span class="type-label">{{ type.label }}</span>
          </div>
        </div>
      </div>

      <!-- 标题 -->
      <div class="form-section">
        <van-field 
          v-model="formData.title"
          label="标题"
          placeholder="请输入标题（10-50字）"
          maxlength="50"
          show-word-limit
          :rules="[{ required: true, message: '请输入标题' }]"
        />
      </div>

      <!-- 内容 -->
      <div class="form-section">
        <van-field 
          v-model="formData.content"
          type="textarea"
          label="内容"
          placeholder="请详细描述..."
          rows="5"
          maxlength="500"
          show-word-limit
          autosize
        />
      </div>

      <!-- 失物招领专属字段 -->
      <template v-if="formData.type === 'LOST_FOUND'">
        <div class="form-section">
          <van-field 
            v-model="formData.itemType"
            label="物品类型"
            placeholder="如：校园卡、钥匙、手机..."
          />
        </div>
        <div class="form-section">
          <van-field 
            v-model="formData.contact"
            label="联系方式"
            placeholder="微信/电话"
          />
        </div>
      </template>

      <!-- 地点 -->
      <div class="form-section">
        <van-field 
          v-model="formData.location"
          label="相关地点"
          placeholder="在哪里发生的？"
        />
      </div>

      <!-- 图片上传 -->
      <div class="form-section">
        <div class="section-title">添加图片（可选）</div>
        <van-uploader 
          v-model="imageList"
          :max-count="6"
          :after-read="afterRead"
          multiple
        />
      </div>

      <!-- 提交按钮 -->
      <div class="submit-section">
        <van-button 
          type="primary" 
          block 
          round
          :loading="submitting"
          :disabled="!isValid"
          @click="submitPost"
        >
          发布帖子
        </van-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { createPost, POST_TYPES } from '@/api/circle'
import { showToast, showSuccessToast } from 'vant'

const router = useRouter()

const types = [
  { value: 'LOST_FOUND', label: '失物招领', icon: '🔍' },
  { value: 'WARNING', label: '避雷/红黑榜', icon: '⚠️' },
  { value: 'EXPERIENCE', label: '经验分享', icon: '💡' }
]

const formData = reactive({
  type: 'LOST_FOUND',
  title: '',
  content: '',
  location: '',
  itemType: '',
  contact: ''
})

const imageList = ref([])
const submitting = ref(false)

const isValid = computed(() => {
  return formData.type && formData.title.trim().length >= 5
})

const afterRead = async (file) => {
  // 模拟上传，实际应调用上传 API
  file.status = 'done'
  file.url = file.content
}

const submitPost = async () => {
  if (!isValid.value) {
    showToast('请填写完整信息')
    return
  }

  submitting.value = true
  
  try {
    const postData = {
      type: formData.type,
      title: formData.title.trim(),
      content: formData.content.trim(),
      location: formData.location.trim(),
      itemType: formData.itemType.trim(),
      contact: formData.contact.trim(),
      images: imageList.value.map(f => f.url || f.content).join(',')
    }

    const res = await createPost(postData)
    
    if (res.success) {
      showSuccessToast('发布成功')
      router.replace('/circle')
    } else {
      showToast(res.message || '发布失败')
    }
  } catch (e) {
    showToast('发布失败，请重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.create-post-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.form-container {
  padding: 16px;
}

.form-section {
  background: white;
  border-radius: 12px;
  margin-bottom: 12px;
  overflow: hidden;
}

.section-title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  padding: 12px 16px 8px;
}

.type-selector {
  display: flex;
  padding: 8px 16px 16px;
  gap: 12px;
}

.type-option {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px 8px;
  background: #f5f5f5;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s;
  border: 2px solid transparent;
}

.type-option.active {
  background: linear-gradient(135deg, #667eea20 0%, #764ba220 100%);
  border-color: #667eea;
}

.type-icon {
  font-size: 28px;
  margin-bottom: 8px;
}

.type-label {
  font-size: 12px;
  color: #666;
  text-align: center;
}

.type-option.active .type-label {
  color: #667eea;
  font-weight: 600;
}

.submit-section {
  padding: 24px 0;
}

:deep(.van-button--primary) {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border: none;
}

:deep(.van-uploader__preview) {
  margin: 8px;
}
</style>
