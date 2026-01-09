<template>
  <div class="about-page">
    <van-nav-bar
      title="关于我们"
      left-arrow
      @click-left="$router.back()"
    />
    
    <div class="content">
      <div class="logo-section">
        <div class="logo">📦</div>
        <h2>Uni-Bounty</h2>
        <p class="version">v1.0.0</p>
      </div>
      
      <van-cell-group inset>
        <van-cell title="应用名称" value="Uni-Bounty 校园悬赏" />
        <van-cell title="版本号" value="1.0.0" />
        <van-cell title="开发团队" value="大学生创新团队" />
      </van-cell-group>
      
      <div class="description">
        <h3>产品介绍</h3>
        <p>Uni-Bounty 是一款专为大学生打造的校园悬赏任务平台。</p>
        <p>我们致力于为同学们提供便捷的互助服务，让校园生活更加美好。</p>
      </div>
      
      <div class="contact">
        <h3>联系我们</h3>
        <p>📧 邮箱：support@example.com</p>
        <p>🌐 官网：www.example.com</p>
        <p>📱 微信公众号：Uni-Bounty</p>
      </div>
      
      <div class="copyright">
        <p>© 2025 Uni-Bounty. All rights reserved.</p>
        <p>Made with ❤️ by 大学生创新团队</p>
      </div>
    </div>
  </div>
</template>

<script setup>
</script>

<style lang="scss" scoped>
.about-page {
  min-height: 100vh;
  background: #f5f5f5;
}

.content {
  padding: 20px;
}

.logo-section {
  text-align: center;
  padding: 40px 20px;
  background: white;
  border-radius: 16px;
  margin-bottom: 20px;
  
  .logo {
    font-size: 80px;
    margin-bottom: 16px;
  }
  
  h2 {
    font-size: 24px;
    color: #333;
    margin-bottom: 8px;
  }
  
  .version {
    color: #999;
    font-size: 14px;
  }
}

.description,
.contact {
  background: white;
  border-radius: 16px;
  padding: 20px;
  margin-bottom: 20px;
  
  h3 {
    font-size: 16px;
    color: #333;
    margin-bottom: 12px;
  }
  
  p {
    color: #666;
    line-height: 1.8;
    margin: 8px 0;
  }
}

.copyright {
  text-align: center;
  padding: 30px 20px;
  color: #999;
  font-size: 12px;
  
  p {
    margin: 4px 0;
  }
}
</style>
