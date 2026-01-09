<template>
  <div class="help-page">
    <van-nav-bar
      title="帮助中心"
      left-arrow
      @click-left="$router.back()"
    />
    
    <van-collapse v-model="activeNames" accordion>
      <van-collapse-item title="如何发布任务？" name="1">
        <p>1. 点击底部"发布"按钮</p>
        <p>2. 填写任务详情信息</p>
        <p>3. 设置赏金金额</p>
        <p>4. 提交发布</p>
      </van-collapse-item>
      
      <van-collapse-item title="如何接单？" name="2">
        <p>1. 在任务大厅浏览任务</p>
        <p>2. 点击感兴趣的任务查看详情</p>
        <p>3. 点击"抢单"按钮</p>
        <p>4. 完成任务后点击"确认送达"</p>
      </van-collapse-item>
      
      <van-collapse-item title="赏金如何结算？" name="3">
        <p>任务完成后，发布者确认收货，赏金会自动转入接单者账户。</p>
      </van-collapse-item>
      
      <van-collapse-item title="如何取消订单？" name="4">
        <p>在订单未被接单前，发布者可以在"我的订单"中取消任务。</p>
      </van-collapse-item>
      
      <van-collapse-item title="如何联系客服？" name="5">
        <p>您可以通过"意见反馈"功能联系我们，或发送邮件至：support@example.com</p>
      </van-collapse-item>
    </van-collapse>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const activeNames = ref(['1'])
</script>

<style lang="scss" scoped>
.help-page {
  min-height: 100vh;
  background: #f5f5f5;
  
  :deep(.van-collapse-item__content) {
    padding: 16px;
    line-height: 1.8;
    color: #666;
    
    p {
      margin: 8px 0;
    }
  }
}
</style>
