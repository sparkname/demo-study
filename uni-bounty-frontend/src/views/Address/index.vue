<template>
  <div class="address-page">
    <van-nav-bar
      title="地址管理"
      left-arrow
      @click-left="$router.back()"
    />
    
    <!-- 地址列表 -->
    <div v-if="addressList.length > 0" class="address-list">
      <div 
        v-for="addr in addressList" 
        :key="addr.id" 
        class="address-item"
        @click="selectAddress(addr)"
      >
        <div class="address-content">
          <div class="header">
            <span class="name">{{ addr.name }}</span>
            <span class="phone">{{ addr.phone }}</span>
            <van-tag v-if="addr.isDefault" type="primary" size="small">默认</van-tag>
          </div>
          <div class="detail">{{ addr.fullAddress }}</div>
        </div>
        <div class="address-actions">
          <van-icon name="edit" @click.stop="editAddress(addr)" />
          <van-icon name="delete-o" @click.stop="deleteAddress(addr)" />
        </div>
      </div>
    </div>
    
    <!-- 空状态 -->
    <div v-else class="empty-state">
      <div class="icon">📍</div>
      <p>暂无收货地址</p>
    </div>
    
    <!-- 添加按钮 -->
    <div class="add-btn-wrapper">
      <van-button type="primary" block round @click="showAddDialog = true">
        + 添加新地址
      </van-button>
    </div>
    
    <!-- 添加/编辑地址弹窗 -->
    <van-popup 
      v-model:show="showAddDialog" 
      position="bottom" 
      round
      :style="{ height: '70%' }"
    >
      <div class="address-form">
        <div class="form-header">
          <span class="title">{{ editingAddress ? '编辑地址' : '新增地址' }}</span>
          <van-icon name="cross" @click="closeForm" />
        </div>
        
        <van-form @submit="onSubmit">
          <van-cell-group inset>
            <van-field
              v-model="form.name"
              name="name"
              label="联系人"
              placeholder="请输入联系人姓名"
              :rules="[{ required: true, message: '请填写联系人' }]"
            />
            <van-field
              v-model="form.phone"
              name="phone"
              label="手机号"
              placeholder="请输入手机号"
              :rules="[{ required: true, message: '请填写手机号' }]"
            />
            <van-field
              v-model="form.building"
              name="building"
              label="宿舍楼/地点"
              placeholder="如：3号宿舍楼"
              :rules="[{ required: true, message: '请填写地点' }]"
            />
            <van-field
              v-model="form.room"
              name="room"
              label="详细门牌"
              placeholder="如：305室"
            />
            <van-field name="isDefault" label="设为默认">
              <template #input>
                <van-switch v-model="form.isDefault" />
              </template>
            </van-field>
          </van-cell-group>
          
          <div class="form-actions">
            <van-button round block type="primary" native-type="submit">
              保存地址
            </van-button>
          </div>
        </van-form>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast, showFailToast } from 'vant'

const router = useRouter()

// 地址列表（从 localStorage 读取）
const addressList = ref([])

// 弹窗控制
const showAddDialog = ref(false)
const editingAddress = ref(null)

// 表单数据
const form = reactive({
  name: '',
  phone: '',
  building: '',
  room: '',
  isDefault: false
})

// 读取地址列表
function loadAddresses() {
  const saved = localStorage.getItem('addressList')
  if (saved) {
    try {
      addressList.value = JSON.parse(saved)
    } catch (e) {
      addressList.value = []
    }
  }
}

// 保存地址列表
function saveAddresses() {
  localStorage.setItem('addressList', JSON.stringify(addressList.value))
}

// 重置表单
function resetForm() {
  form.name = ''
  form.phone = ''
  form.building = ''
  form.room = ''
  form.isDefault = false
  editingAddress.value = null
}

// 关闭表单
function closeForm() {
  showAddDialog.value = false
  resetForm()
}

// 编辑地址
function editAddress(addr) {
  editingAddress.value = addr
  form.name = addr.name
  form.phone = addr.phone
  form.building = addr.building || ''
  form.room = addr.room || ''
  form.isDefault = addr.isDefault
  showAddDialog.value = true
}

// 删除地址
async function deleteAddress(addr) {
  try {
    await showConfirmDialog({
      title: '确认删除',
      message: '确定要删除这个地址吗？',
      confirmButtonColor: '#FF5722'
    })
    
    const index = addressList.value.findIndex(a => a.id === addr.id)
    if (index > -1) {
      addressList.value.splice(index, 1)
      saveAddresses()
      showSuccessToast('删除成功')
    }
  } catch {
    // 取消
  }
}

// 选择地址（可用于回传给上一个页面）
function selectAddress(addr) {
  // 如果需要选择地址回传，可以在这里处理
  selectedId.value = addr?.id
}

// 提交表单
function onSubmit() {
  const fullAddress = form.building + (form.room ? ' ' + form.room : '')
  
  if (editingAddress.value) {
    // 编辑模式
    const index = addressList.value.findIndex(a => a.id === editingAddress.value.id)
    if (index > -1) {
      // 如果设为默认，取消其他默认
      if (form.isDefault) {
        addressList.value.forEach(a => a.isDefault = false)
      }
      addressList.value[index] = {
        ...addressList.value[index],
        name: form.name,
        phone: form.phone,
        building: form.building,
        room: form.room,
        fullAddress,
        isDefault: form.isDefault
      }
    }
  } else {
    // 新增模式
    if (form.isDefault) {
      addressList.value.forEach(a => a.isDefault = false)
    }
    addressList.value.push({
      id: Date.now(),
      name: form.name,
      phone: form.phone,
      building: form.building,
      room: form.room,
      fullAddress,
      isDefault: form.isDefault || addressList.value.length === 0
    })
  }
  
  saveAddresses()
  showSuccessToast(editingAddress.value ? '修改成功' : '添加成功')
  closeForm()
}

onMounted(() => {
  loadAddresses()
})
</script>

<style lang="scss" scoped>
.address-page {
  min-height: 100vh;
  background: #f5f5f5;
  padding-bottom: 80px;
}

.address-list {
  padding: 12px;
}

.address-item {
  display: flex;
  align-items: center;
  padding: 16px;
  background: #fff;
  border-radius: 12px;
  margin-bottom: 12px;
  
  .address-content {
    flex: 1;
    
    .header {
      display: flex;
      align-items: center;
      gap: 12px;
      margin-bottom: 8px;
      
      .name {
        font-size: 16px;
        font-weight: 600;
        color: #333;
      }
      
      .phone {
        font-size: 14px;
        color: #666;
      }
    }
    
    .detail {
      font-size: 14px;
      color: #999;
      line-height: 1.5;
    }
  }
  
  .address-actions {
    display: flex;
    gap: 16px;
    
    .van-icon {
      font-size: 20px;
      color: #999;
      
      &:active {
        color: #FF5722;
      }
    }
  }
}

.empty-state {
  padding: 100px 20px;
  text-align: center;
  
  .icon {
    font-size: 64px;
    margin-bottom: 20px;
  }
  
  p {
    color: #999;
    margin-bottom: 30px;
  }
}

.add-btn-wrapper {
  position: fixed;
  left: 16px;
  right: 16px;
  bottom: 20px;
}

.address-form {
  height: 100%;
  display: flex;
  flex-direction: column;
  
  .form-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 16px;
    border-bottom: 1px solid #eee;
    
    .title {
      font-size: 16px;
      font-weight: 600;
    }
    
    .van-icon {
      font-size: 20px;
      color: #999;
    }
  }
  
  .form-actions {
    padding: 20px 16px;
  }
}
</style>
