<template>
  <van-popup
    v-model:show="visible"
    position="bottom"
    round
    safe-area-inset-bottom
    :style="{ maxHeight: '80vh' }"
  >
    <div class="report-popup">
      <div class="popup-header">
        <span class="title">举报{{ targetTypeLabel }}</span>
        <van-icon name="cross" @click="close" />
      </div>

      <div class="popup-body">
        <!-- 举报原因选择 -->
        <div class="section">
          <div class="section-title">请选择举报原因</div>
          <div class="reason-list">
            <div
              v-for="reason in reasons"
              :key="reason"
              :class="['reason-item', { selected: selectedReason === reason }]"
              @click="selectedReason = reason"
            >
              <van-icon v-if="selectedReason === reason" name="success" color="#007AFF" />
              <span>{{ reason }}</span>
            </div>
          </div>
        </div>

        <!-- 详细描述 -->
        <div class="section">
          <div class="section-title">详细说明（可选）</div>
          <van-field
            v-model="description"
            type="textarea"
            placeholder="请描述具体问题，帮助我们更好地处理..."
            rows="3"
            maxlength="200"
            show-word-limit
          />
        </div>
      </div>

      <div class="popup-footer">
        <van-button
          type="primary"
          round
          block
          :loading="submitting"
          :disabled="!selectedReason"
          @click="submit"
        >
          提交举报
        </van-button>
      </div>
    </div>
  </van-popup>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { showSuccessToast, showToast } from 'vant'
import { reportApi } from '@/api/report'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  targetType: {
    type: String,
    default: 'TASK' // TASK 或 USER
  },
  targetId: {
    type: [Number, String],
    required: true
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const reasons = ref([])
const selectedReason = ref('')
const description = ref('')
const submitting = ref(false)

const targetTypeLabel = computed(() => {
  return props.targetType === 'USER' ? '用户' : '任务'
})

// 加载举报原因
async function loadReasons() {
  try {
    const res = await reportApi.getReasons(props.targetType)
    if (res.success) {
      reasons.value = res.reasons
    }
  } catch (e) {
    // 使用默认原因
    if (props.targetType === 'USER') {
      reasons.value = ['冒充他人', '恶意行为', '垃圾信息', '违规操作', '其他问题']
    } else {
      reasons.value = ['虚假信息', '涉及违法', '存在欺诈', '骚扰信息', '其他问题']
    }
  }
}

// 提交举报
async function submit() {
  if (!selectedReason.value) {
    showToast('请选择举报原因')
    return
  }

  submitting.value = true
  try {
    const res = await reportApi.submit({
      targetType: props.targetType,
      targetId: props.targetId,
      reason: selectedReason.value,
      description: description.value.trim()
    })

    if (res.success) {
      showSuccessToast(res.message || '举报已提交')
      emit('success')
      close()
    } else {
      showToast(res.message || '提交失败')
    }
  } catch (e) {
    showToast('提交失败')
  } finally {
    submitting.value = false
  }
}

function close() {
  visible.value = false
  // 重置状态
  setTimeout(() => {
    selectedReason.value = ''
    description.value = ''
  }, 300)
}

watch(() => props.modelValue, (val) => {
  if (val) {
    loadReasons()
  }
})

onMounted(() => {
  if (props.modelValue) {
    loadReasons()
  }
})
</script>

<style lang="scss" scoped>
.report-popup {
  padding: 16px;
  padding-bottom: 24px;
}

.popup-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 16px;
  border-bottom: 1px solid #f2f2f7;

  .title {
    font-size: 17px;
    font-weight: 600;
    color: #1c1c1e;
  }

  .van-icon {
    font-size: 20px;
    color: #8e8e93;
    cursor: pointer;
  }
}

.popup-body {
  padding: 16px 0;

  .section {
    margin-bottom: 20px;

    .section-title {
      font-size: 15px;
      font-weight: 600;
      color: #1c1c1e;
      margin-bottom: 12px;
    }
  }

  .reason-list {
    display: flex;
    flex-wrap: wrap;
    gap: 10px;

    .reason-item {
      display: flex;
      align-items: center;
      gap: 6px;
      padding: 8px 16px;
      background: #f2f2f7;
      border-radius: 20px;
      font-size: 14px;
      color: #1c1c1e;
      cursor: pointer;
      transition: all 0.2s;

      &.selected {
        background: rgba(0, 122, 255, 0.1);
        color: #007aff;
        border: 1px solid #007aff;
      }

      &:not(.selected):active {
        opacity: 0.7;
      }
    }
  }

  :deep(.van-field) {
    background: #f2f2f7;
    border-radius: 12px;
    padding: 12px;
  }
}

.popup-footer {
  padding-top: 8px;
}
</style>
