<template>
  <div class="task-detail-skeleton">
    <!-- 地图区域骨架 -->
    <div class="map-skeleton skeleton"></div>
    
    <!-- 发布者卡片骨架 -->
    <div class="card-skeleton publisher">
      <div class="avatar-skeleton skeleton"></div>
      <div class="info-skeleton">
        <div class="line skeleton" style="width: 60%"></div>
        <div class="line skeleton" style="width: 40%"></div>
      </div>
    </div>
    
    <!-- 赏金卡片骨架 -->
    <div class="card-skeleton bounty">
      <div class="line skeleton" style="width: 30%; margin: 0 auto"></div>
      <div class="bounty-num skeleton"></div>
    </div>
    
    <!-- 详情卡片骨架 -->
    <div class="card-skeleton detail">
      <div class="line skeleton" style="width: 50%"></div>
      <div class="line skeleton" style="width: 80%"></div>
      <div class="line skeleton" style="width: 100%"></div>
      <div class="line skeleton" style="width: 70%"></div>
      <div class="images-skeleton">
        <div class="img skeleton"></div>
        <div class="img skeleton"></div>
        <div class="img skeleton"></div>
      </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.task-detail-skeleton {
  min-height: 100vh;
  background: $bg-color;
}

.map-skeleton {
  height: 200px;
  background: $void-light;
}

.card-skeleton {
  margin: 12px 16px;
  padding: 16px;
  background: #fff;
  border-radius: $radius-lg;
  
  &.publisher {
    display: flex;
    align-items: center;
    margin-top: -20px;
    position: relative;
    z-index: 1;
    
    .avatar-skeleton {
      width: 48px;
      height: 48px;
      border-radius: 50%;
    }
    
    .info-skeleton {
      flex: 1;
      margin-left: 12px;
    }
  }
  
  &.bounty {
    text-align: center;
    padding: 24px;
    
    .bounty-num {
      width: 120px;
      height: 48px;
      margin: 12px auto 0;
      border-radius: 8px;
    }
  }
  
  &.detail {
    .images-skeleton {
      display: grid;
      grid-template-columns: repeat(3, 1fr);
      gap: 8px;
      margin-top: 16px;
      
      .img {
        aspect-ratio: 1;
        border-radius: 8px;
      }
    }
  }
}

.line {
  height: 16px;
  border-radius: 4px;
  margin-bottom: 12px;
  
  &:last-child {
    margin-bottom: 0;
  }
}
</style>
