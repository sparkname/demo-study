<template>
  <div class="post-detail-page">
    <!-- 头部 -->
    <van-nav-bar 
      title="帖子详情" 
      left-arrow 
      @click-left="router.back()"
      :border="false"
    />

    <div class="content-wrapper" v-if="post">
      <!-- 帖子内容 -->
      <div class="post-content-card">
        <div class="post-header">
          <div class="author-info">
            <van-image 
              :src="post.authorAvatar || defaultAvatar" 
              class="author-avatar"
              round
              fit="cover"
            />
            <div class="author-meta">
              <span class="author-name">{{ post.authorName || '未知用户' }}</span>
              <span class="post-time">{{ formatTime(post.createTime) }}</span>
            </div>
          </div>
          <div class="post-type-tag" :class="post.type?.toLowerCase()">
            {{ getTypeLabel(post.type) }}
          </div>
        </div>

        <h1 class="post-title">{{ post.title }}</h1>
        <p class="post-text">{{ post.content }}</p>

        <!-- 图片 -->
        <div class="post-images" v-if="post.images">
          <van-image 
            v-for="(img, idx) in post.images.split(',')" 
            :key="idx"
            :src="img"
            class="post-image"
            fit="cover"
            @click="previewImage(idx)"
          />
        </div>

        <!-- 位置和联系方式 -->
        <div class="post-meta">
          <div class="meta-item" v-if="post.location">
            <van-icon name="location-o" />
            <span>{{ post.location }}</span>
          </div>
          <div class="meta-item" v-if="post.itemType">
            <van-icon name="label-o" />
            <span>物品类型：{{ post.itemType }}</span>
          </div>
          <div class="meta-item" v-if="post.contact">
            <van-icon name="phone-o" />
            <span>联系方式：{{ post.contact }}</span>
          </div>
        </div>

        <!-- 统计 -->
        <div class="post-stats">
          <div class="stat-item" @click="toggleLike">
            <van-icon :name="post.isLiked ? 'like' : 'like-o'" :color="post.isLiked ? '#ff4757' : ''" />
            <span>{{ post.likeCount || 0 }}</span>
          </div>
          <div class="stat-item">
            <van-icon name="eye-o" />
            <span>{{ post.viewCount || 0 }}</span>
          </div>
          <div class="stat-item">
            <van-icon name="comment-o" />
            <span>{{ comments.length }}</span>
          </div>
        </div>

        <!-- 状态标记 -->
        <div class="status-banner resolved" v-if="post.status === 1">
          ✅ 问题已解决
        </div>
      </div>

      <!-- 评论区 -->
      <div class="comments-section">
        <h3 class="section-title">💬 评论 ({{ comments.length }})</h3>
        
        <div v-if="comments.length === 0" class="empty-comments">
          暂无评论，快来发表第一条吧
        </div>

        <div 
          v-for="comment in comments" 
          :key="comment.id" 
          class="comment-item"
        >
          <van-image 
            :src="comment.authorAvatar || defaultAvatar" 
            class="comment-avatar"
            round
            fit="cover"
          />
          <div class="comment-content">
            <div class="comment-header">
              <span class="comment-author">{{ comment.authorName || '未知用户' }}</span>
              <span class="comment-time">{{ formatTime(comment.createTime) }}</span>
            </div>
            <p class="comment-text">
              <span v-if="comment.replyToUserName" class="reply-to">
                回复 @{{ comment.replyToUserName }}：
              </span>
              {{ comment.content }}
            </p>
          </div>
        </div>
      </div>
    </div>

    <!-- 加载中 -->
    <div class="loading-state" v-else>
      <van-loading type="spinner" />
    </div>

    <!-- 评论输入框 -->
    <div class="comment-input-bar">
      <input 
        v-model="commentText" 
        class="comment-input"
        placeholder="写评论..."
        @keyup.enter="submitComment"
      />
      <van-button 
        type="primary" 
        size="small"
        :disabled="!commentText.trim()"
        @click="submitComment"
      >
        发送
      </van-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getPostDetail, getComments, addComment, toggleLike as apiToggleLike, POST_TYPES } from '@/api/circle'
import { showToast, showImagePreview } from 'vant'

const route = useRoute()
const router = useRouter()

const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

const post = ref(null)
const comments = ref([])
const commentText = ref('')
const loading = ref(false)

const fetchPost = async () => {
  try {
    const res = await getPostDetail(route.params.id)
    if (res.success) {
      post.value = res.post
    } else {
      showToast(res.message || '帖子不存在')
      router.back()
    }
  } catch (e) {
    showToast('加载失败')
  }
}

const fetchComments = async () => {
  try {
    const res = await getComments(route.params.id)
    if (res.success) {
      comments.value = res.comments || []
    }
  } catch (e) {
    console.error('加载评论失败', e)
  }
}

const toggleLike = async () => {
  try {
    const res = await apiToggleLike(post.value.id)
    if (res.success) {
      post.value.isLiked = res.liked
      post.value.likeCount = post.value.likeCount + (res.liked ? 1 : -1)
      showToast(res.message)
    }
  } catch (e) {
    showToast('操作失败')
  }
}

const submitComment = async () => {
  if (!commentText.value.trim()) return
  
  try {
    const res = await addComment(post.value.id, { content: commentText.value.trim() })
    if (res.success) {
      comments.value.push(res.comment)
      commentText.value = ''
      showToast('评论成功')
    } else {
      showToast(res.message || '评论失败')
    }
  } catch (e) {
    showToast('评论失败')
  }
}

const previewImage = (index) => {
  if (post.value?.images) {
    const images = post.value.images.split(',')
    showImagePreview({ images, startPosition: index })
  }
}

const getTypeLabel = (type) => {
  return POST_TYPES[type]?.label || type
}

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now - date
  
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  
  return date.toLocaleDateString() + ' ' + date.toLocaleTimeString().slice(0, 5)
}

onMounted(() => {
  fetchPost()
  fetchComments()
})
</script>

<style scoped>
.post-detail-page {
  min-height: 100vh;
  background: #f5f5f5;
  padding-bottom: 80px;
}

.content-wrapper {
  padding: 16px;
}

.post-content-card {
  background: white;
  border-radius: 16px;
  padding: 16px;
  margin-bottom: 16px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.post-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.author-info {
  display: flex;
  align-items: center;
  gap: 12px;
}

.author-avatar {
  width: 44px;
  height: 44px;
}

.author-meta {
  display: flex;
  flex-direction: column;
}

.author-name {
  font-weight: 600;
  color: #333;
}

.post-time {
  font-size: 12px;
  color: #999;
}

.post-type-tag {
  padding: 4px 12px;
  border-radius: 12px;
  font-size: 12px;
  font-weight: 500;
}

.post-type-tag.lost_found {
  background: #dbeafe;
  color: #3b82f6;
}

.post-type-tag.warning {
  background: #fee2e2;
  color: #ef4444;
}

.post-type-tag.experience {
  background: #d1fae5;
  color: #10b981;
}

.post-title {
  font-size: 20px;
  font-weight: 700;
  color: #333;
  margin: 0 0 12px;
  line-height: 1.4;
}

.post-text {
  font-size: 15px;
  color: #555;
  line-height: 1.8;
  margin: 0 0 16px;
  white-space: pre-wrap;
}

.post-images {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-bottom: 16px;
}

.post-image {
  aspect-ratio: 1;
  border-radius: 8px;
  overflow: hidden;
}

.post-meta {
  margin-bottom: 16px;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #666;
  margin-bottom: 8px;
}

.post-stats {
  display: flex;
  gap: 24px;
  padding-top: 16px;
  border-top: 1px solid #f0f0f0;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: #666;
  cursor: pointer;
}

.status-banner {
  margin-top: 16px;
  padding: 12px;
  border-radius: 8px;
  text-align: center;
  font-weight: 500;
}

.status-banner.resolved {
  background: #d1fae5;
  color: #10b981;
}

.comments-section {
  background: white;
  border-radius: 16px;
  padding: 16px;
}

.section-title {
  font-size: 16px;
  font-weight: 600;
  margin: 0 0 16px;
}

.empty-comments {
  text-align: center;
  color: #999;
  padding: 24px;
}

.comment-item {
  display: flex;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #f5f5f5;
}

.comment-item:last-child {
  border-bottom: none;
}

.comment-avatar {
  width: 36px;
  height: 36px;
  flex-shrink: 0;
}

.comment-content {
  flex: 1;
}

.comment-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 4px;
}

.comment-author {
  font-weight: 600;
  font-size: 14px;
  color: #333;
}

.comment-time {
  font-size: 12px;
  color: #999;
}

.comment-text {
  font-size: 14px;
  color: #555;
  line-height: 1.6;
  margin: 0;
}

.reply-to {
  color: #667eea;
}

.loading-state {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 200px;
}

.comment-input-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: white;
  border-top: 1px solid #eee;
  z-index: 100;
}

.comment-input {
  flex: 1;
  padding: 10px 16px;
  border: 1px solid #e0e0e0;
  border-radius: 20px;
  font-size: 14px;
  outline: none;
}

.comment-input:focus {
  border-color: #667eea;
}
</style>
