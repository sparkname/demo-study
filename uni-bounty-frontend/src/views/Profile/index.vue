<template>
  <div class="profile-page">
    <!-- 顶部大标题 -->
    <div class="large-title-area safe-area-top">
      <h1>我的</h1>
    </div>
  
    <!-- 用户信息卡片 (可点击) -->
    <div class="user-card-container">
      <div v-if="isLoggedIn" class="user-card glass-card" @click="goToSettings">
        <van-image 
          :src="userInfo.avatar || defaultAvatar" 
          round 
          width="64" 
          height="64"
          fit="cover"
          class="avatar-shadow"
          @click.stop="handleAvatarClick"
        />
        <div class="info">
          <h2 class="nickname">{{ userInfo.nickname }}</h2>
          <div class="credit-pill" @click.stop="goToCredit">
            <van-icon name="diamond" color="#007AFF" />
            <span>信誉分 {{ userInfo.reputationScore || userInfo.creditScore || 100 }}</span>
            <van-icon name="arrow" size="12" color="#8E8E93" style="margin-left: 2px" />
          </div>
        </div>
        <van-icon name="arrow" class="arrow-icon" />
      </div>
      
      <div v-else class="user-card glass-card" @click="goToLogin">
        <div class="avatar-placeholder">
          <van-icon name="user-circle-o" />
        </div>
        <div class="info">
          <h2 class="nickname">点击登录</h2>
          <p class="sub-text">登录体验更多功能</p>
        </div>
        <van-icon name="arrow" class="arrow-icon" />
      </div>
    </div>
    
    <!-- 数据统计 (iOS Widget Style) -->
    <div v-if="isLoggedIn" class="stats-row">
      <div class="stat-widget" @click="goToWallet">
        <span class="label">余额</span>
        <span class="value">¥{{ userInfo.balance?.toFixed(2) || '0.00' }}</span>
      </div>
      <div class="stat-widget" @click="goToOrders('PUBLISHED')">
        <span class="label">发布</span>
        <span class="value">{{ taskStats.publishCount || 0 }}</span>
      </div>
      <div class="stat-widget" @click="goToOrders('RECEIVED')">
        <span class="label">接单</span>
        <span class="value">{{ taskStats.receiveCount || 0 }}</span>
      </div>
      <div class="stat-widget">
        <span class="label">好评率</span>
        <span class="value">{{ taskStats.completeRate || 0 }}%</span>
      </div>
    </div>
    
    <!-- 功能菜单 -->
    <div class="menu-section">
      <van-cell-group inset class="ios-group">
        <van-cell 
          title="我的钱包" 
          is-link 
          @click="goToWallet"
          center
        >
          <template #icon>
            <div class="cell-icon icon-blue"><van-icon name="gold-coin" /></div>
          </template>
        </van-cell>
        <van-cell 
          title="消息通知" 
          is-link 
          @click="goToMessages"
          center
        >
          <template #icon>
             <div class="cell-icon icon-red"><van-icon name="bell" /></div>
          </template>
          <template v-if="unreadCount" #value>
            <van-badge :content="unreadCount" />
          </template>
        </van-cell>
        <van-cell 
          title="地址管理" 
          is-link 
          @click="goToAddress"
          center
        >
          <template #icon>
             <div class="cell-icon icon-green"><van-icon name="location" /></div>
          </template>
        </van-cell>
        <van-cell 
          title="实名认证" 
          is-link
          @click="goToVerification"
          center
        >
          <template #icon>
             <div class="cell-icon icon-orange"><van-icon name="certificate" /></div>
          </template>
          <template #value>
            <span :class="userInfo.isVerified ? 'status-verified' : 'status-unverified'">
              {{ userInfo.isVerified ? '已认证' : '未认证' }}
            </span>
          </template>
        </van-cell>
        <van-cell 
          title="邀请有礼" 
          is-link
          @click="goToInvite"
          center
        >
          <template #icon>
             <div class="cell-icon icon-pink"><van-icon name="gift" /></div>
          </template>
          <template #value>
            <span class="invite-promo">得 ¥5.00</span>
          </template>
        </van-cell>
      </van-cell-group>
      
      <!-- 新功能区域 -->
      <van-cell-group inset class="ios-group mt-lg">
        <van-cell 
          title="🤖 AI 智能客服" 
          is-link 
          @click="goToAiChat"
          center
          label="7×24 小时智能问答"
        >
          <template #icon>
             <div class="cell-icon icon-purple"><van-icon name="chat" /></div>
          </template>
        </van-cell>
        <van-cell 
          title="📊 数据大屏" 
          is-link 
          @click="goToDashboard"
          center
          label="平台运营数据概览"
        >
          <template #icon>
             <div class="cell-icon icon-teal"><van-icon name="chart-trending-o" /></div>
          </template>
        </van-cell>
      </van-cell-group>
      
      <van-cell-group inset class="ios-group mt-lg">
        <van-cell 
          title="帮助中心" 
          is-link 
          @click="goToHelp"
          center
        >
          <template #icon>
             <div class="cell-icon icon-gray"><van-icon name="question" /></div>
          </template>
        </van-cell>
        <van-cell 
          title="意见反馈" 
          is-link 
          @click="goToFeedback"
          center
        >
          <template #icon>
             <div class="cell-icon icon-gray"><van-icon name="comment" /></div>
          </template>
        </van-cell>
        <van-cell 
          title="关于我们" 
          is-link 
          @click="goToAbout"
          center
        >
          <template #icon>
             <div class="cell-icon icon-gray"><van-icon name="info" /></div>
          </template>
        </van-cell>
      </van-cell-group>
    </div>
    
    <!-- 退出登录 -->
    <div v-if="isLoggedIn" class="logout-section">
      <button class="logout-btn" @click="handleLogout">
        退出登录
      </button>
    </div>
    
    <!-- 版本信息 -->
    <div class="version">
      <p>Uni-Bounty v1.0.0</p>
    </div>
    
    <!-- 头像操作弹窗 -->
    <van-action-sheet 
      v-model:show="showActionSheet" 
      :actions="actionSheetActions" 
      cancel-text="取消" 
      close-on-click-action
      @select="onSelectAction" 
    />
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast, showLoadingToast, showSuccessToast, showFailToast } from 'vant'
import { useUserStore } from '@/stores/user'
import { userApi } from '@/api/user'
import { taskApi } from '@/api/task'
import { uploadApi } from '@/api/upload'
import { DEFAULT_AVATAR } from '@/utils/constants'

const router = useRouter()
const userStore = useUserStore()

// 默认头像
const defaultAvatar = DEFAULT_AVATAR

// 用户任务统计数据
const taskStats = ref({
  publishCount: 0,
  receiveCount: 0,
  completeRate: 0
})

const isLoggedIn = computed(() => userStore.isLoggedIn)
const userInfo = computed(() => userStore.userInfo)
const unreadCount = computed(() => userStore.unreadCount)

// 头像上传相关
const fileInput = ref(null)
// 2. 新增：控制 ActionSheet 显示的变量
const showActionSheet = ref(false)
const actionSheetActions = [
  { name: '拍照', value: 'camera' },
  { name: '从相册选择', value: 'album' },
]

function goToLogin() {
  router.push('/login')
}

function goToWallet() {
  router.push('/wallet')
}

function goToMessages() {
  router.push('/messages')
}

function goToAddress() {
  router.push('/address')
}

function goToVerification() {
  router.push('/verification')
}

function goToHelp() {
  router.push('/help')
}

function goToFeedback() {
  router.push('/feedback')
}

function goToAbout() {
  router.push('/about')
}

function goToSettings() {
  // 可以跳转到设置页面
  // router.push('/settings')
}

function goToInvite() {
  router.push('/invite')
}

function goToCredit() {
  router.push('/credit')
}

function goToAiChat() {
  router.push('/ai-chat')
}

function goToDashboard() {
  router.push('/dashboard')
}

// 点击头像
async function handleAvatarClick() {
  showActionSheet.value = true
}

// 4. 新增：处理 ActionSheet 选择后的逻辑
async function onSelectAction(action) {
  showActionSheet.value = false // 关闭弹窗
  
  // 创建隐藏的文件输入框
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/*'
  
  if (action.value === 'camera') {
    input.capture = 'environment'
  }
  
  input.onchange = async (e) => {
    const file = e.target.files[0]
    if (file) {
      await uploadAvatar(file)
    }
  }
  
  input.click()
}

// 上传头像
async function uploadAvatar(file) {
  // 验证文件大小 (最大2MB)
  if (file.size > 2 * 1024 * 1024) {
    showFailToast('图片大小不能超过2MB')
    return
  }
  
  const toast = showLoadingToast({
    message: '上传中...',
    forbidClick: true,
    duration: 0
  })
  
  try {
    // 第一步：上传图片到 MinIO 获取 URL
    const uploadRes = await uploadApi.uploadImage(file, 'AVATAR')
    
    // 兼容多种响应格式
    let imageUrl = null
    if (uploadRes && uploadRes.code === 200 && uploadRes.data) {
      imageUrl = uploadRes.data.url || uploadRes.data.imageUrl || uploadRes.data.path ||
                 (typeof uploadRes.data === 'string' ? uploadRes.data : null)
    }
    
    if (!imageUrl) {
      toast.close()
      showFailToast('图片上传失败，请检查网络')
      return
    }
    
    // 第二步：更新用户头像 URL 到服务器
    const updateRes = await userApi.updateAvatar(imageUrl)
    
    // 兼容多种成功响应格式
    const isSuccess = updateRes && (updateRes.code === 200 || updateRes.code === 0)
    
    if (isSuccess) {
      // 服务器更新成功，同步更新本地状态
      userStore.updateUserInfo({ avatar: imageUrl })
      
      // 重新获取用户信息以确保同步
      try {
        await userStore.fetchUserInfo()
      } catch (e) {
        // 忽略获取用户信息失败
      }
      
      toast.close()
      showSuccessToast('头像更新成功')
    } else {
      toast.close()
      showFailToast(updateRes?.message || updateRes?.msg || '头像更新失败')
    }
    
  } catch (error) {
    toast.close()
    showFailToast('上传失败，请重试')
  }
}

function goToOrders(type) {
  router.push({ path: '/orders', query: { type } })
}

// 加载用户任务统计
async function loadTaskStats() {
  if (!userStore.isLoggedIn) return
  
  try {
    const res = await taskApi.getUserStats()
    if (res.code === 200 && res.data) {
      taskStats.value = res.data
    }
  } catch (error) {
    // 忽略统计加载失败
  }
}

async function handleLogout() {
  try {
    await showConfirmDialog({
      title: '确认退出',
      message: '确定要退出登录吗？',
      confirmButtonColor: '#FF3B30'
    })
    
    userStore.logout()
    router.replace('/')
  } catch {
    // 取消
  }
}

// 组件挂载时加载统计数据
onMounted(() => {
  loadTaskStats()
})
</script>

<style lang="scss" scoped>
.profile-page {
  min-height: 100vh;
  background: $bg-color;
  padding-bottom: 90px;
}

.large-title-area {
  padding: 16px 24px;
  
  h1 {
    font-size: 34px;
    font-weight: 700;
    color: #000;
  }
}

.user-card-container {
  padding: 0 16px;
  margin-bottom: 24px;
}

.user-card {
  display: flex;
  align-items: center;
  padding: 24px;
  
  .avatar-shadow {
    box-shadow: 0 4px 12px rgba(0,0,0,0.1);
  }
  
  .avatar-placeholder {
    width: 64px;
    height: 64px;
    background: #F2F2F7;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 32px;
    color: #C7C7CC;
  }
  
  .info {
    flex: 1;
    margin-left: 20px;
    
    .nickname {
      font-size: 20px;
      font-weight: 600;
      color: $text-primary;
      margin-bottom: 8px;
    }
    
    .credit-pill {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      padding: 4px 10px;
      background: #F2F2F7;
      border-radius: 20px;
      font-size: 13px;
      color: $text-secondary;
    }
    
    .sub-text {
      font-size: 14px;
      color: $text-secondary;
    }
  }
  
  .arrow-icon {
    font-size: 16px;
    color: $text-tertiary;
  }
}

.stats-row {
  display: flex;
  padding: 0 16px;
  gap: 12px;
  margin-bottom: 24px;
  overflow-x: auto;
  
  // Hide scrollbar
  &::-webkit-scrollbar { display: none; }
  
  .stat-widget {
    flex: 1;
    min-width: 80px;
    background: #fff;
    padding: 16px 12px;
    border-radius: 16px;
    text-align: center;
    box-shadow: $shadow-sm;
    
    .label {
      display: block;
      font-size: 12px;
      color: $text-secondary;
      margin-bottom: 6px;
    }
    
    .value {
      font-size: 18px;
      font-weight: 600;
      color: $text-primary;
      font-family: $font-family-number;
    }
  }
}

.menu-section {
  .ios-group {
    border-radius: 16px;
    overflow: hidden;
    background: #fff;
    
    :deep(.van-cell) {
      padding: 16px;
      background: transparent;
      
      &::after { left: 56px; right: 0; }
    }
    
    .cell-icon {
      width: 28px;
      height: 28px;
      border-radius: 6px;
      display: flex;
      align-items: center;
      justify-content: center;
      color: #fff;
      font-size: 16px;
      margin-right: 12px;
      
      &.icon-blue { background: #007AFF; }
      &.icon-red { background: #FF3B30; }
      &.icon-green { background: #34C759; }
      &.icon-orange { background: #FF9500; }
      &.icon-gray { background: #8E8E93; }
      &.icon-pink { background: #FF2D55; }
      &.icon-purple { background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); }
      &.icon-teal { background: linear-gradient(135deg, #11998e 0%, #38ef7d 100%); }
    }
  }
}

.invite-promo {
  color: #FF2D55;
  font-weight: 600;
  font-size: 13px;
}

.logout-section {
  padding: 0 16px;
  margin-top: 32px;
  
  .logout-btn {
    width: 100%;
    background: #fff;
    border: none;
    color: #FF3B30;
    font-size: 17px;
    font-weight: 500;
    padding: 16px;
    border-radius: 16px;
  }
}

.version {
  text-align: center;
  padding: 24px;
  
  p {
    font-size: 12px;
    color: $text-tertiary;
  }
}

.status-verified {
  color: $success-color;
}

.status-unverified {
  color: $text-tertiary;
}
</style>
