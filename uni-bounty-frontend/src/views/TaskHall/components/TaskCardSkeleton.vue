<template>
  <div class="task-card-skeleton">
    <div class="skeleton-icon skeleton"></div>
    <div class="skeleton-content">
      <div class="skeleton-title skeleton"></div>
      <div class="skeleton-meta skeleton"></div>
      <div class="skeleton-tags">
        <div class="skeleton-tag skeleton"></div>
        <div class="skeleton-tag skeleton"></div>
      </div>
    </div>
    <div class="skeleton-bounty skeleton"></div>
  </div>
</template>

<style lang="scss" scoped>
.task-card-skeleton {
  display: flex;
  align-items: flex-start;
  padding: 16px;
  margin: 12px 16px;
  background: rgba(255, 255, 255, 0.4);
  border-radius: $radius-lg;
  border: 1px solid rgba(255, 255, 255, 0.3);
}

.skeleton-icon {
  width: 44px;
  height: 44px;
  border-radius: $radius-md;
  flex-shrink: 0;
}

.skeleton-content {
  flex: 1;
  margin: 0 12px;
}

.skeleton-title {
  width: 70%;
  height: 18px;
  border-radius: 4px;
  margin-bottom: 8px;
}

.skeleton-meta {
  width: 40%;
  height: 14px;
  border-radius: 4px;
  margin-bottom: 8px;
}

.skeleton-tags {
  display: flex;
  gap: 6px;
}

.skeleton-tag {
  width: 50px;
  height: 18px;
  border-radius: 4px;
}

.skeleton-bounty {
  width: 50px;
  height: 32px;
  border-radius: 4px;
  flex-shrink: 0;
}
</style>
