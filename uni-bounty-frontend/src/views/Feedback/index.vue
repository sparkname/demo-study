<template>
  <div class="feedback-page">
    <van-nav-bar
      title="意见反馈"
      left-arrow
      @click-left="$router.back()"
    />
    
    <div class="content">
      <van-form @submit="onSubmit">
        <van-cell-group inset>
          <van-field
            v-model="form.type"
            is-link
            readonly
            label="反馈类型"
            placeholder="请选择反馈类型"
            @click="showTypePicker = true"
          />
          <van-field
            v-model="form.content"
            rows="5"
            autosize
            label="反馈内容"
            type="textarea"
            maxlength="500"
            placeholder="请详细描述您遇到的问题或建议"
            show-word-limit
            :rules="[{ required: true, message: '请填写反馈内容' }]"
          />
          <van-field
            v-model="form.contact"
            label="联系方式"
            placeholder="请留下您的联系方式（选填）"
          />
        </van-cell-group>
        
        <div class="submit-btn">
          <van-button round block type="primary" native-type="submit">
            提交反馈
          </van-button>
        </div>
      </van-form>
    </div>
    
    <van-popup v-model:show="showTypePicker" position="bottom">
      <van-picker
        :columns="typeOptions"
        @confirm="onTypeConfirm"
        @cancel="showTypePicker = false"
        show-toolbar
      />
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { showSuccessToast, showFailToast } from 'vant'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const form = reactive({
  type: '',
  content: '',
  contact: ''
})

const showTypePicker = ref(false)
const submitting = ref(false)
const typeOptions = [
  { text: '功能建议', value: '功能建议' },
  { text: '问题反馈', value: '问题反馈' },
  { text: '界面优化', value: '界面优化' },
  { text: '其他', value: '其他' }
]

function onTypeConfirm({ selectedOptions }) {
  form.type = selectedOptions[0]?.text || ''
  showTypePicker.value = false
}

async function onSubmit() {
  if (!form.type) {
    showFailToast('请选择反馈类型')
    return
  }
  
  submitting.value = true
  
  try {
    // 模拟提交
    await new Promise(resolve => setTimeout(resolve, 1000))
    
    // 保存反馈到本地（实际应该发送到后端）
    const feedbackList = JSON.parse(localStorage.getItem('feedbackList') || '[]')
    feedbackList.push({
      id: Date.now(),
      type: form.type,
      content: form.content,
      contact: form.contact,
      userId: userStore.userId,
      createdAt: new Date().toISOString()
    })
    localStorage.setItem('feedbackList', JSON.stringify(feedbackList))
    
    showSuccessToast('提交成功，感谢您的反馈！')
    setTimeout(() => {
      router.back()
    }, 1500)
  } catch (error) {
    showFailToast('提交失败，请重试')
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.feedback-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.content {
  padding: 20px;
}

.submit-btn {
  margin-top: 30px;
}
</style>
