<template>
  <div class="verification-page">
    <van-nav-bar
      title="实名认证"
      left-arrow
      @click-left="$router.back()"
    />
    
    <div class="content">
      <!-- 已认证状态 -->
      <div v-if="isVerified" class="status-card verified">
        <van-icon name="passed" size="48" color="#4CAF50" />
        <h3>已完成实名认证</h3>
        <p>您的身份信息已通过验证</p>
        <div class="verified-info">
          <div class="info-row">
            <span class="label">姓名：</span>
            <span class="value">{{ maskedName }}</span>
          </div>
          <div class="info-row">
            <span class="label">身份证：</span>
            <span class="value">{{ maskedIdCard }}</span>
          </div>
        </div>
      </div>
      
      <!-- 未认证状态 -->
      <template v-else>
        <div class="status-card">
          <van-icon name="warning-o" size="48" color="#FF9800" />
          <h3>您还未实名认证</h3>
          <p>实名认证后可享受更多服务</p>
        </div>
        
        <div class="benefits">
          <h4>认证后可享受：</h4>
          <div class="benefit-item">
            <van-icon name="checked" color="#4CAF50" />
            <span>提升信誉分，更容易接单</span>
          </div>
          <div class="benefit-item">
            <van-icon name="checked" color="#4CAF50" />
            <span>发布任务额度更高</span>
          </div>
          <div class="benefit-item">
            <van-icon name="checked" color="#4CAF50" />
            <span>优先参与平台活动</span>
          </div>
        </div>
        
        <van-form @submit="onSubmit">
          <van-cell-group inset>
            <van-field
              v-model="form.realName"
              name="realName"
              label="真实姓名"
              placeholder="请输入真实姓名"
              :rules="[{ required: true, message: '请填写姓名' }]"
            />
            <van-field
              v-model="form.idCard"
              name="idCard"
              label="身份证号"
              placeholder="请输入18位身份证号"
              maxlength="18"
              :rules="[
                { required: true, message: '请填写身份证号' },
                { pattern: /^[1-9]\d{5}(18|19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx]$/, message: '身份证格式不正确' }
              ]"
            />
            <van-field
              v-model="form.studentId"
              name="studentId"
              label="学号"
              placeholder="请输入学号（选填）"
            />
          </van-cell-group>
          
          <div class="agreement">
            <van-checkbox v-model="agreed" shape="square" icon-size="16">
              我已阅读并同意
              <a href="javascript:;" @click.stop="showAgreement">《用户认证协议》</a>
            </van-checkbox>
          </div>
          
          <div class="submit-btn">
            <van-button 
              round 
              block 
              type="primary" 
              native-type="submit"
              :disabled="!agreed"
              :loading="submitting"
            >
              提交认证
            </van-button>
          </div>
        </van-form>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showSuccessToast, showFailToast, showDialog } from 'vant'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

// 认证状态
const isVerified = ref(false)
const verifiedData = ref(null)
const submitting = ref(false)
const agreed = ref(false)

const form = reactive({
  realName: '',
  idCard: '',
  studentId: ''
})

// 脱敏显示
const maskedName = computed(() => {
  if (!verifiedData.value?.realName) return ''
  const name = verifiedData.value.realName
  if (name.length <= 1) return name
  return name[0] + '*'.repeat(name.length - 1)
})

const maskedIdCard = computed(() => {
  if (!verifiedData.value?.idCard) return ''
  const id = verifiedData.value.idCard
  return id.slice(0, 4) + '**********' + id.slice(-4)
})

// 检查认证状态
function checkVerification() {
  const saved = localStorage.getItem('verificationData')
  if (saved) {
    try {
      verifiedData.value = JSON.parse(saved)
      isVerified.value = true
      // 同步到 userStore
      userStore.updateUserInfo({ isVerified: true })
    } catch (e) {
      isVerified.value = false
    }
  }
}

// 显示协议
function showAgreement() {
  showDialog({
    title: '用户认证协议',
    message: `
1. 您提交的身份信息仅用于平台实名认证，我们将严格保护您的隐私。

2. 请确保提交的信息真实有效，如发现虚假信息，平台有权取消认证并追究责任。

3. 实名认证后，您的信誉分将获得提升，可享受更多平台服务。

4. 如需更换实名信息，请联系客服处理。
    `,
    confirmButtonText: '我已了解'
  })
}

// 提交认证
async function onSubmit() {
  if (!agreed.value) {
    showFailToast('请先同意认证协议')
    return
  }
  
  submitting.value = true
  
  try {
    // 模拟认证过程
    await new Promise(resolve => setTimeout(resolve, 1500))
    
    // 保存认证数据
    const data = {
      realName: form.realName,
      idCard: form.idCard,
      studentId: form.studentId,
      verifiedAt: new Date().toISOString()
    }
    localStorage.setItem('verificationData', JSON.stringify(data))
    
    // 更新状态
    verifiedData.value = data
    isVerified.value = true
    userStore.updateUserInfo({ isVerified: true })
    
    showSuccessToast('认证成功')
  } catch (error) {
    showFailToast('认证失败，请重试')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  checkVerification()
})
</script>

<style lang="scss" scoped>
.verification-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.content {
  padding: 20px;
}

.status-card {
  background: white;
  border-radius: 16px;
  padding: 40px 20px;
  text-align: center;
  margin-bottom: 20px;
  
  h3 {
    margin: 16px 0 8px;
    font-size: 18px;
    color: #333;
  }
  
  p {
    color: #999;
    font-size: 14px;
  }
  
  &.verified {
    .verified-info {
      margin-top: 24px;
      padding-top: 20px;
      border-top: 1px solid #eee;
      text-align: left;
      
      .info-row {
        display: flex;
        align-items: center;
        margin-bottom: 12px;
        
        .label {
          color: #999;
          width: 80px;
        }
        
        .value {
          color: #333;
          font-weight: 500;
        }
      }
    }
  }
}

.benefits {
  background: white;
  border-radius: 16px;
  padding: 20px;
  margin-bottom: 20px;
  
  h4 {
    font-size: 15px;
    color: #333;
    margin-bottom: 16px;
  }
  
  .benefit-item {
    display: flex;
    align-items: center;
    gap: 10px;
    margin-bottom: 12px;
    
    span {
      font-size: 14px;
      color: #666;
    }
    
    &:last-child {
      margin-bottom: 0;
    }
  }
}

.agreement {
  padding: 20px 16px;
  
  a {
    color: #FF5722;
  }
}

.submit-btn {
  padding: 0 16px;
}
</style>
