<template>
  <div class="wallet-page">
    <van-nav-bar
      title="我的钱包"
      left-arrow
      @click-left="goBack"
    />
    
    <!-- 余额卡片 -->
    <div class="balance-card">
      <div class="balance-info">
        <p class="label">账户余额 (元)</p>
        <div class="amount">
          <span class="value">{{ currentBalance?.toFixed(2) || '0.00' }}</span>
        </div>
        <p class="frozen" v-if="walletInfo.frozenBalance > 0">
          冻结金额：¥{{ walletInfo.frozenBalance?.toFixed(2) }}
        </p>
      </div>
      <div class="actions">
        <van-button type="primary" round size="small" @click="handleWithdraw">
          提现
        </van-button>
        <van-button plain round size="small" @click="handleRecharge">
          充值
        </van-button>
      </div>
    </div>
    
    <!-- 数据统计 -->
    <div class="stats-row">
      <div class="stat-item">
        <span class="value">¥{{ walletInfo.totalIncome?.toFixed(2) || '0.00' }}</span>
        <span class="label">累计收入</span>
      </div>
      <div class="stat-item">
        <span class="value">¥{{ walletInfo.totalExpense?.toFixed(2) || '0.00' }}</span>
        <span class="label">累计支出</span>
      </div>
      <div class="stat-item">
        <span class="value refund">¥{{ walletInfo.totalRefund?.toFixed(2) || '0.00' }}</span>
        <span class="label">退回金额</span>
      </div>
    </div>
    
    <!-- 交易记录 -->
    <div class="transaction-section">
      <div class="section-header">
        <h3>交易记录</h3>
      </div>
      
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多记录了"
        @load="loadTransactions"
      >
        <div 
          v-for="item in transactions"
          :key="item.transactionId || item.id"
          class="transaction-item"
        >
          <div class="info">
            <div class="title-row">
              <h4>{{ item.title }}</h4>
              <van-tag 
                v-if="item.type === 'REFUND'" 
                type="warning" 
                size="small"
              >
                退回
              </van-tag>
            </div>
            <p>{{ formatTime(item.createTime) }}</p>
          </div>
          <div :class="['amount', getAmountClass(item.type)]">
            {{ getAmountPrefix(item.type) }}¥{{ (item.amount || 0).toFixed(2) }}
          </div>
        </div>
        
        <!-- 空状态 -->
        <div v-if="!loading && transactions.length === 0" class="empty-state">
          <div class="empty-icon">💸</div>
          <p class="empty-text">暂无交易记录</p>
        </div>
      </van-list>
    </div>
    
    <!-- 提现弹窗 -->
    <van-action-sheet
      v-model:show="showWithdraw"
      title="提现"
    >
      <div class="withdraw-form">
        <van-field
          v-model="withdrawAmount"
          type="number"
          label="提现金额"
          placeholder="请输入提现金额"
        />
        <p class="hint">可提现金额：¥{{ walletInfo.canWithdraw?.toFixed(2) || '0.00' }}</p>
        
        <van-radio-group v-model="withdrawType" class="withdraw-type">
          <van-radio name="ALIPAY">
            <template #icon>
              <span class="type-icon">💳</span>
            </template>
            支付宝
          </van-radio>
          <van-radio name="WECHAT">
            <template #icon>
              <span class="type-icon">💚</span>
            </template>
            微信
          </van-radio>
        </van-radio-group>
        
        <van-button 
          type="primary" 
          block 
          round
          :loading="withdrawing"
          @click="confirmWithdraw"
        >
          确认提现
        </van-button>
      </div>
    </van-action-sheet>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue' // 1. 引入 computed
import { useRouter } from 'vue-router'
import { showToast, showSuccessToast, showFailToast } from 'vant' // 修复 Toast 引用
import { walletApi } from '@/api/wallet'
// 2. 引入 UserStore
import { useUserStore } from '@/stores/user'
import dayjs from 'dayjs'

const router = useRouter()
// 3. 初始化 Store
const userStore = useUserStore()

// 钱包信息
// 注意：这里删掉了 balance，因为我们要用 Store 里的
const walletInfo = reactive({
  frozenBalance: 0,
  totalIncome: 0,
  totalExpense: 0,
  canWithdraw: 0
})

// 4. 【关键修复】使用计算属性直接读取 Store 里的余额
// 这样只要 Store 变了（比如个人中心变了），这里也会自动变
const currentBalance = computed(() => userStore.userInfo.balance || 0)

// 交易记录
const transactions = ref([])
const loading = ref(false)
const finished = ref(false)
const page = ref(1)

// 提现相关
const showWithdraw = ref(false)
const withdrawAmount = ref('')
const withdrawType = ref('ALIPAY')
const withdrawing = ref(false)

// 获取钱包信息
async function fetchWalletInfo() {
  try {
    const res = await walletApi.getInfo()

    if (res.code === 200) {
      // 合并数据
      Object.assign(walletInfo, res.data)
      
      // 【同步策略】如果接口返回了余额，顺便更新一下 Store，确保两边一致
      if (res.data.balance !== undefined) {
         userStore.updateUserInfo({ balance: res.data.balance })
      }
    }
  } catch (error) {
    // 忽略获取钱包信息失败
  }
}

// 加载交易记录
async function loadTransactions() {
  if (loading.value || finished.value) return
  
  loading.value = true
  
  try {
    const res = await walletApi.getTransactions({
      page: page.value,
      pageSize: 20
    })
    
    if (res.code === 200) {
      // 兼容 list 可能是 null 的情况
      const list = res.data.list || []
      transactions.value.push(...list)
      page.value++
      
      if (list.length === 0 || transactions.value.length >= res.data.total) {
        finished.value = true
      }
    } else {
        finished.value = true
    }
  } catch (error) {
    finished.value = true
  } finally {
    loading.value = false
  }
}

// 提现
function handleWithdraw() {
  showWithdraw.value = true
}

async function confirmWithdraw() {
  const amount = parseFloat(withdrawAmount.value)
  
  if (!amount || amount <= 0) {
    showToast('请输入正确的提现金额')
    return
  }
  
  // 使用 currentBalance 判断
  if (amount > walletInfo.canWithdraw && amount > currentBalance.value) {
    showToast('提现金额超过可提现余额')
    return
  }
  
  withdrawing.value = true
  
  try {
    const res = await walletApi.withdraw({
      amount,
      withdrawType: withdrawType.value,
      account: ''
    })
    
    if (res.code === 200) {
      showSuccessToast('提现申请已提交')
      showWithdraw.value = false
      withdrawAmount.value = ''
      // 刷新数据
      fetchWalletInfo()
    } else {
      showFailToast(res.message || '提现失败')
    }
  } catch (error) {
    showFailToast('网络错误')
  } finally {
    withdrawing.value = false
  }
}

// 充值
function handleRecharge() {
  showToast('充值功能开发中...')
}

// 格式化时间
function formatTime(time) {
  if (!time) return ''
  return dayjs(time).format('MM-DD HH:mm')
}

// 获取金额样式类
function getAmountClass(type) {
  if (type === 'INCOME' || type === 'REFUND') return 'income'
  if (type === 'EXPENSE') return 'expense'
  return ''
}

// 获取金额前缀
function getAmountPrefix(type) {
  if (type === 'INCOME' || type === 'REFUND') return '+'
  if (type === 'EXPENSE') return '-'
  return ''
}

// 返回
function goBack() {
  router.back()
}

onMounted(() => {
  fetchWalletInfo()
  // 也可以在这里手动加载第一页流水
  loadTransactions()
})
</script>

<style lang="scss" scoped>
.wallet-page {
  min-height: 100vh;
  background: $bg-color;
}

.balance-card {
  margin: 16px;
  padding: 24px;
  background: linear-gradient(135deg, $primary-color 0%, $primary-light 100%);
  border-radius: $radius-xl;
  color: #fff;
  
  .balance-info {
    margin-bottom: 20px;
    
    .label {
      font-size: 13px;
      opacity: 0.9;
      margin-bottom: 8px;
    }
    
    .amount {
      .value {
        font-family: $font-family-number;
        font-size: 40px;
        font-weight: 700;
      }
    }
    
    .frozen {
      font-size: 12px;
      opacity: 0.8;
      margin-top: 8px;
    }
  }
  
  .actions {
    display: flex;
    gap: 12px;
    
    .van-button {
      flex: 1;
      
      &.van-button--plain {
        color: #fff;
        border-color: rgba(255,255,255,0.5);
        background: transparent;
      }
    }
  }
}

.stats-row {
  display: flex;
  margin: 0 16px;
  padding: 16px;
  background: #fff;
  border-radius: $radius-lg;
  
  .stat-item {
    flex: 1;
    text-align: center;
    
    .value {
      display: block;
      font-family: $font-family-number;
      font-size: 18px;
      font-weight: 600;
      color: $text-primary;
      margin-bottom: 4px;
      
      &.refund {
        color: #FF9800;
      }
    }
    
    .label {
      font-size: 12px;
      color: $text-secondary;
    }
    
    &:not(:last-child) {
      border-right: 1px solid $border-color;
    }
  }
}

.transaction-section {
  margin-top: 16px;
  
  .section-header {
    padding: 16px;
    
    h3 {
      font-size: 16px;
      font-weight: 600;
      color: $text-primary;
    }
  }
}

.transaction-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px;
  background: #fff;
  margin-bottom: 1px;
  
  .info {
    .title-row {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 4px;
    }
    
    h4 {
      font-size: 14px;
      color: $text-primary;
    }
    
    p {
      font-size: 12px;
      color: $text-secondary;
    }
  }
  
  .amount {
    font-family: $font-family-number;
    font-size: 16px;
    font-weight: 600;
    
    &.income {
      color: $success-dark;
    }
    
    &.expense {
      color: $text-primary;
    }
  }
}

.withdraw-form {
  padding: 20px;
  
  .hint {
    font-size: 12px;
    color: $text-secondary;
    margin: 8px 0 20px;
    padding-left: 16px;
  }
  
  .withdraw-type {
    margin-bottom: 24px;
    
    .van-radio {
      margin-bottom: 12px;
      
      .type-icon {
        font-size: 20px;
        margin-right: 8px;
      }
    }
  }
}

.empty-state {
  padding: 60px 20px;
  text-align: center;
  
  .empty-icon {
    font-size: 48px;
    margin-bottom: 12px;
  }
  
  .empty-text {
    color: $text-secondary;
    font-size: 14px;
  }
}
</style>
