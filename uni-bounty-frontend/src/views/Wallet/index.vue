<template>
  <div class="wallet-page">
    <!-- Floating Decorations -->
    <FloatingDecorations :count="6" :seed="456" />

    <!-- Header -->
    <header class="wallet-header">
      <div class="header-top">
        <button class="back-btn" @click="goBack">
          <span class="icon">←</span>
        </button>
        <span class="header-title">我的资产</span>
        <div class="header-spacer"></div>
      </div>

      <!-- Balance Card -->
      <div class="balance-container">
        <div class="balance-card">
          <div class="card-pattern"></div>
          <div class="balance-label">
            <span>总资产估值 (CNY)</span>
            <span class="eye-icon">👁️</span>
          </div>
          <div class="balance-amount">
            <span class="currency">¥</span>
            <span class="amount-value">{{ (currentBalance || 0).toFixed(2) }}</span>
          </div>
          
          <div class="balance-meta">
            <div class="meta-item">
              <span class="label">冻结金额</span>
              <span class="value">¥{{ walletInfo.frozenBalance?.toFixed(2) || '0.00' }}</span>
            </div>
            <div class="meta-item">
              <span class="label">可提现</span>
              <span class="value">¥{{ walletInfo.canWithdraw?.toFixed(2) || '0.00' }}</span>
            </div>
          </div>
        </div>

        <!-- Action Buttons -->
        <div class="wallet-actions">
          <MaxButton 
            class="action-btn recharge-btn"
            variant="primary"
            icon="⚡"
            @click="handleRecharge"
          >
            急速充值
          </MaxButton>
          <MaxButton 
            class="action-btn withdraw-btn"
            variant="outline"
            icon="💸"
            @click="handleWithdraw"
          >
            申请提现
          </MaxButton>
        </div>
      </div>
    </header>

    <!-- Content Area -->
    <div class="wallet-content">
      <!-- Income/Expense Stats -->
      <div class="stats-grid">
        <div class="stat-card income">
          <div class="icon">📈</div>
          <div class="info">
            <span class="label">累计收入</span>
            <span class="value">¥{{ (walletInfo.totalIncome || 0).toFixed(2) }}</span>
          </div>
        </div>
        <div class="stat-card expense">
          <div class="icon">📉</div>
          <div class="info">
            <span class="label">累计支出</span>
            <span class="value">¥{{ (walletInfo.totalExpense || 0).toFixed(2) }}</span>
          </div>
        </div>
        <div class="stat-card refund">
          <div class="icon">↩️</div>
          <div class="info">
            <span class="label">退款金额</span>
            <span class="value">¥{{ (walletInfo.totalRefund || 0).toFixed(2) }}</span>
          </div>
        </div>
      </div>

      <!-- Transactions -->
      <div class="transactions-section">
        <div class="section-title">
          <h3>账单明细</h3>
          <span class="filter">全部 ▼</span>
        </div>

        <van-list
          v-model:loading="loading"
          :finished="finished"
          finished-text="没有更多记录了"
          @load="loadTransactions"
          class="transaction-list"
        >
          <div 
            v-for="(item, index) in transactions"
            :key="item.transactionId || item.id"
            class="trans-item"
            :style="{ animationDelay: `${index * 0.05}s` }"
          >
            <div class="trans-icon" :class="getTransTypeClass(item.type)">
              {{ getTransIcon(item.type) }}
            </div>
            
            <div class="trans-info">
              <div class="trans-main">
                <span class="trans-title">{{ item.title }}</span>
                <span class="trans-amount" :class="getAmountClass(item.type)">
                  {{ getAmountPrefix(item.type) }}¥{{ (item.amount || 0).toFixed(2) }}
                </span>
              </div>
              <div class="trans-sub">
                <span class="trans-time">{{ formatTime(item.createTime) }}</span>
                <span v-if="item.type === 'REFUND'" class="trans-tag">退款</span>
              </div>
            </div>
          </div>

          <!-- Empty State -->
          <div v-if="!loading && transactions.length === 0" class="empty-state">
            <span class="empty-emoji">🧾</span>
            <p>暂无账单记录</p>
          </div>
        </van-list>
      </div>
    </div>

    <!-- Withdraw Action Sheet -->
    <van-action-sheet v-model:show="showWithdraw" title="提现申请" :close-on-click-overlay="true">
      <div class="withdraw-sheet">
        <div class="sheet-input">
          <span class="currency">¥</span>
          <input 
            v-model="withdrawAmount" 
            type="number" 
            placeholder="0.00"
            ref="withdrawInput"
          >
        </div>
        <div class="sheet-meta">
          <span>可提现余额 ¥{{ walletInfo.canWithdraw?.toFixed(2) }}</span>
          <span class="all-btn" @click="withdrawAmount = walletInfo.canWithdraw">全部提现</span>
        </div>

        <div class="pay-methods">
          <div 
            class="method-item" 
            :class="{ active: withdrawType === 'ALIPAY' }"
            @click="withdrawType = 'ALIPAY'"
          >
            <span class="icon">💙</span>
            <span>支付宝</span>
            <div class="check">✓</div>
          </div>
          <div 
            class="method-item" 
            :class="{ active: withdrawType === 'WECHAT' }"
            @click="withdrawType = 'WECHAT'"
          >
            <span class="icon">💚</span>
            <span>微信支付</span>
            <div class="check">✓</div>
          </div>
        </div>

        <MaxButton 
          block 
          size="lg"
          :loading="withdrawing"
          @click="confirmWithdraw"
        >
          确认提现
        </MaxButton>
      </div>
    </van-action-sheet>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { showToast, showSuccessToast, showFailToast } from 'vant'
import { walletApi } from '@/api/wallet'
import { useUserStore } from '@/stores/user'
import { MaxButton, FloatingDecorations } from '@/components/ui'
import dayjs from 'dayjs'

const router = useRouter()
const userStore = useUserStore()

// State
const walletInfo = reactive({
  frozenBalance: 0,
  totalIncome: 0,
  totalExpense: 0,
  totalRefund: 0,
  canWithdraw: 0
})

const currentBalance = computed(() => userStore.userInfo.balance || 0)
const transactions = ref([])
const loading = ref(false)
const finished = ref(false)
const page = ref(1)

// Withdraw State
const showWithdraw = ref(false)
const withdrawAmount = ref('')
const withdrawType = ref('ALIPAY')
const withdrawing = ref(false)

// Init
onMounted(() => {
  fetchWalletInfo()
  loadTransactions()
})

async function fetchWalletInfo() {
  try {
    const res = await walletApi.getInfo()
    if (res.code === 200) {
      Object.assign(walletInfo, res.data)
      if (res.data.balance !== undefined) {
         userStore.updateUserInfo({ balance: res.data.balance })
      }
    }
  } catch (error) {
    console.error('Failed to fetch wallet info', error)
  }
}

async function loadTransactions() {
  if (loading.value || finished.value) return
  loading.value = true
  
  try {
    const res = await walletApi.getTransactions({
      page: page.value,
      pageSize: 20
    })
    
    if (res.code === 200) {
      const list = res.data.list || []
      transactions.value.push(...list)
      page.value++
      if (list.length === 0 || transactions.value.length >= (res.data.total || 0)) {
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

// Helpers
function formatTime(time) {
  if (!time) return ''
  return dayjs(time).format('MM-DD HH:mm')
}

function getTransTypeClass(type) {
  if (['INCOME', 'REFUND'].includes(type)) return 'type-income'
  return 'type-expense'
}

function getTransIcon(type) {
  switch(type) {
    case 'INCOME': return '💰'
    case 'EXPENSE': return '💸'
    case 'REFUND': return '↩️'
    case 'WITHDRAW': return '🏦'
    default: return '📄'
  }
}

function getAmountClass(type) {
  return ['INCOME', 'REFUND'].includes(type) ? 'text-income' : 'text-expense'
}

function getAmountPrefix(type) {
  return ['INCOME', 'REFUND'].includes(type) ? '+' : '-'
}

// Actions
function goBack() {
  router.back()
}

function handleRecharge() {
  showToast('充值功能即将上线 🚀')
}

function handleWithdraw() {
  showWithdraw.value = true
  withdrawAmount.value = ''
}

async function confirmWithdraw() {
  const amount = parseFloat(withdrawAmount.value)
  if (!amount || amount <= 0) {
    showToast('请输入有效金额')
    return
  }
  
  if (amount > walletInfo.canWithdraw || amount > currentBalance.value) {
    showToast('余额不足')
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
      showSuccessToast('申请提交成功')
      showWithdraw.value = false
      fetchWalletInfo()
      // Refresh list
      page.value = 1
      transactions.value = []
      finished.value = false
      loadTransactions()
    } else {
      showFailToast(res.message || '提现失败')
    }
  } catch (error) {
    showFailToast('网络错误')
  } finally {
    withdrawing.value = false
  }
}
</script>

<style lang="scss" scoped>
.wallet-page {
  min-height: 100vh;
  background: $void;
  color: $foreground;
  position: relative;
  overflow-x: hidden;
  padding-bottom: 40px;
}

.wallet-header {
  background: linear-gradient(180deg, rgba($void-light, 0.95) 0%, rgba($void, 0.95) 100%);
  padding: $space-4;
  padding-top: calc($space-4 + env(safe-area-inset-top));
  border-bottom-left-radius: 30px;
  border-bottom-right-radius: 30px;
  box-shadow: 0 10px 30px rgba(0,0,0,0.2);
  position: relative;
  z-index: 10;
  
  .header-top {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: $space-6;
    
    .back-btn {
      width: 40px;
      height: 40px;
      border-radius: 50%;
      background: rgba($foreground, 0.1);
      border: 1px solid rgba($foreground, 0.1);
      color: $foreground;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 20px;
      transition: all 0.2s;
      
      &:hover {
        background: $accent-1;
        border-color: $accent-1;
      }
    }
    
    .header-title {
      font-family: $font-heading;
      font-size: $text-lg;
      font-weight: 700;
    }
    
    .header-spacer {
      width: 40px;
    }
  }
}

.balance-card {
  background: linear-gradient(135deg, $accent-5, darken($accent-5, 20%));
  border-radius: $radius-2xl;
  padding: $space-6;
  position: relative;
  overflow: hidden;
  box-shadow: 0 8px 20px rgba($accent-5, 0.4);
  border: 1px solid rgba($foreground, 0.2);
  
  .card-pattern {
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    @include pattern-dots($foreground, 20px);
    opacity: 0.1;
  }
  
  .balance-label {
    display: flex;
    align-items: center;
    gap: $space-2;
    color: rgba($foreground, 0.8);
    font-size: $text-sm;
    margin-bottom: $space-2;
  }
  
  .balance-amount {
    display: flex;
    align-items: baseline;
    margin-bottom: $space-6;
    
    .currency {
      font-size: $text-xl;
      font-weight: 700;
      margin-right: 4px;
    }
    
    .amount-value {
      font-family: $font-number;
      font-size: 48px;
      font-weight: 700;
      letter-spacing: -1px;
      text-shadow: 2px 2px 0 rgba(0,0,0,0.1);
    }
  }
  
  .balance-meta {
    display: flex;
    gap: $space-8;
    border-top: 1px solid rgba($foreground, 0.1);
    padding-top: $space-4;
    
    .meta-item {
      display: flex;
      flex-direction: column;
      gap: 2px;
      
      .label {
        font-size: 11px;
        color: rgba($foreground, 0.6);
      }
      
      .value {
        font-family: $font-number;
        font-size: $text-lg;
        font-weight: 600;
      }
    }
  }
}

.wallet-actions {
  display: flex;
  gap: $space-4;
  margin-top: -24px;
  padding: 0 $space-2;
  position: relative;
  z-index: 2;
  
  .action-btn {
    flex: 1;
    height: 50px;
    
    &.recharge-btn {
      box-shadow: 0 4px 15px rgba($accent-1, 0.4);
    }
    
    &.withdraw-btn {
      background: rgba($void, 0.8);
      backdrop-filter: blur(10px);
    }
  }
}

.wallet-content {
  padding: $space-5;
  margin-top: $space-4;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: $space-3;
  margin-bottom: $space-6;
  
  .stat-card {
    background: rgba($void-light, 0.5);
    border: 1px solid rgba($foreground, 0.1);
    border-radius: $radius-lg;
    padding: $space-3;
    display: flex;
    flex-direction: column;
    align-items: center;
    text-align: center;
    gap: $space-2;
    transition: transform 0.2s;
    
    &:hover {
      transform: translateY(-2px);
      background: rgba($void-light, 0.8);
    }
    
    .icon {
      font-size: 20px;
      margin-bottom: 2px;
    }
    
    .label {
      font-size: 11px;
      color: rgba($foreground, 0.5);
    }
    
    .value {
      font-family: $font-number;
      font-size: 14px;
      font-weight: 700;
      color: $foreground;
    }
    
    &.income .value { color: $accent-2; }
    &.expense .value { color: $foreground; }
    &.refund .value { color: $accent-3; }
  }
}

.transactions-section {
  .section-title {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: $space-4;
    
    h3 {
      font-family: $font-heading;
      font-size: $text-lg;
      font-weight: 700;
      margin: 0;
    }
    
    .filter {
      font-size: $text-xs;
      color: rgba($foreground, 0.5);
    }
  }
}

.trans-item {
  display: flex;
  align-items: center;
  padding: $space-4;
  background: rgba($void-light, 0.4);
  margin-bottom: $space-2;
  border-radius: $radius-xl;
  border: 1px solid rgba($foreground, 0.05);
  transition: all 0.2s;
  animation: slideUp 0.3s ease-out backwards;
  
  &:hover {
    background: rgba($void-light, 0.6);
    transform: translateX(4px);
  }
  
  .trans-icon {
    width: 40px;
    height: 40px;
    border-radius: 12px;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 20px;
    margin-right: $space-3;
    flex-shrink: 0;
    
    &.type-income {
      background: rgba($accent-2, 0.15);
      color: $accent-2;
    }
    
    &.type-expense {
      background: rgba($foreground, 0.1);
      color: $foreground;
    }
  }
  
  .trans-info {
    flex: 1;
    min-width: 0;
    
    .trans-main {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 4px;
      
      .trans-title {
        font-size: 14px;
        font-weight: 600;
        color: $foreground;
      }
      
      .trans-amount {
        font-family: $font-number;
        font-size: 16px;
        font-weight: 700;
        
        &.text-income { color: $accent-2; }
        &.text-expense { color: $foreground; }
      }
    }
    
    .trans-sub {
      display: flex;
      justify-content: space-between;
      align-items: center;
      
      .trans-time {
        font-size: 12px;
        color: rgba($foreground, 0.4);
      }
      
      .trans-tag {
        font-size: 10px;
        color: $accent-3;
        background: rgba($accent-3, 0.1);
        padding: 2px 6px;
        border-radius: 4px;
      }
    }
  }
}

.empty-state {
  text-align: center;
  padding: $space-12 0;
  
  .empty-emoji {
    font-size: 48px;
    margin-bottom: $space-4;
    display: block;
    opacity: 0.5;
  }
  
  p {
    color: rgba($foreground, 0.4);
  }
}

// Withdraw Sheet
.withdraw-sheet {
  padding: $space-6;
  background: $void-light;
  
  .sheet-input {
    display: flex;
    align-items: center;
    border-bottom: 2px solid rgba($foreground, 0.1);
    padding: $space-4 0;
    margin: $space-4 0;
    
    .currency {
      font-size: 24px;
      font-weight: 700;
      margin-right: $space-2;
    }
    
    input {
      background: transparent;
      border: none;
      font-family: $font-number;
      font-size: 36px;
      font-weight: 700;
      color: $foreground;
      width: 100%;
      outline: none;
      
      &::placeholder {
        color: rgba($foreground, 0.2);
      }
    }
  }
  
  .sheet-meta {
    display: flex;
    justify-content: space-between;
    font-size: $text-sm;
    color: rgba($foreground, 0.5);
    margin-bottom: $space-8;
    
    .all-btn {
      color: $accent-2;
      font-weight: 600;
      cursor: pointer;
    }
  }
  
  .pay-methods {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: $space-4;
    margin-bottom: $space-8;
    
    .method-item {
      background: rgba($foreground, 0.05);
      border: 2px solid transparent;
      padding: $space-4;
      border-radius: $radius-lg;
      display: flex;
      flex-direction: column;
      align-items: center;
      gap: $space-2;
      cursor: pointer;
      position: relative;
      transition: all 0.2s;
      
      .icon { font-size: 24px; }
      span { font-size: 14px; font-weight: 600; }
      
      .check {
        position: absolute;
        top: 8px;
        right: 8px;
        width: 16px;
        height: 16px;
        background: $accent-2;
        border-radius: 50%;
        font-size: 10px;
        display: flex;
        align-items: center;
        justify-content: center;
        color: $void;
        opacity: 0;
        transform: scale(0);
        transition: all 0.2s;
      }
      
      &.active {
        background: rgba($accent-2, 0.1);
        border-color: $accent-2;
        
        .check {
          opacity: 1;
          transform: scale(1);
        }
      }
    }
  }
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(10px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
