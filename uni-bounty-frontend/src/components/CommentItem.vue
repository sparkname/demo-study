<template>
  <div class="comment-item reply-comment" :style="{ paddingLeft: `${depth * 8}px` }">
    <van-image 
      :src="comment.avatar || defaultAvatar" 
      round 
      :width="depth >= 2 ? 28 : 32" 
      :height="depth >= 2 ? 28 : 32"
      fit="cover"
      class="comment-avatar"
    />
    <div class="comment-body">
      <div class="comment-header">
        <span class="nickname">{{ comment.nickname || comment.username }}</span>
        <template v-if="comment.replyToNickname">
          <span class="reply-to">回复</span>
          <span class="reply-target">@{{ comment.replyToNickname }}</span>
        </template>
        <span class="time">{{ formatTime(comment.createTime) }}</span>
      </div>
      <p class="comment-content">{{ comment.content }}</p>
      <div class="comment-actions">
        <span class="action-btn" @click="$emit('like', comment)">
          <van-icon name="good-job-o" />
          <span v-if="comment.likeCount > 0">{{ comment.likeCount }}</span>
        </span>
        <span 
          v-if="depth < maxDepth" 
          class="action-btn" 
          @click="$emit('reply', comment)"
        >
          <van-icon name="comment-o" />
          <span>回复</span>
        </span>
        <span 
          v-if="isMyComment(comment)" 
          class="action-btn delete" 
          @click="$emit('delete', comment)"
        >
          <van-icon name="delete-o" />
        </span>
      </div>

      <!-- 递归渲染子评论 -->
      <div v-if="comment.children && comment.children.length > 0 && depth < maxDepth" class="nested-replies">
        <CommentItem
          v-for="child in comment.children"
          :key="child.id"
          :comment="child"
          :depth="depth + 1"
          :maxDepth="maxDepth"
          :isMyComment="isMyComment"
          @reply="(c) => $emit('reply', c)"
          @like="(c) => $emit('like', c)"
          @delete="(c) => $emit('delete', c)"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

const props = defineProps({
  comment: {
    type: Object,
    required: true
  },
  depth: {
    type: Number,
    default: 1
  },
  maxDepth: {
    type: Number,
    default: 3
  },
  isMyComment: {
    type: Function,
    required: true
  }
})

defineEmits(['reply', 'like', 'delete'])

const defaultAvatar = 'https://fastly.jsdelivr.net/npm/@vant/assets/cat.jpeg'

// 组件名用于递归
const CommentItem = {
  name: 'CommentItem'
}

function formatTime(time) {
  if (!time) return ''
  if (Array.isArray(time)) {
    const [year, month, day, hour = 0, minute = 0, second = 0] = time
    const date = new Date(year, month - 1, day, hour, minute, second)
    return dayjs(date).fromNow()
  }
  return dayjs(time).fromNow()
}
</script>

<style lang="scss" scoped>
.comment-item.reply-comment {
  display: flex;
  gap: 10px;
  padding: 12px 0;
  border-bottom: 1px solid rgba(0,0,0,0.05);

  &:last-child {
    border-bottom: none;
  }

  .comment-avatar {
    flex-shrink: 0;
  }

  .comment-body {
    flex: 1;
    min-width: 0;

    .comment-header {
      display: flex;
      align-items: center;
      gap: 6px;
      margin-bottom: 4px;
      flex-wrap: wrap;

      .nickname {
        font-size: 13px;
        font-weight: 600;
        color: #1c1c1e;
      }

      .reply-to {
        font-size: 12px;
        color: #8e8e93;
      }

      .reply-target {
        font-size: 13px;
        color: #007aff;
      }

      .time {
        font-size: 11px;
        color: #aeaeb2;
        margin-left: auto;
      }
    }

    .comment-content {
      font-size: 14px;
      line-height: 1.4;
      color: #1c1c1e;
      word-break: break-word;
      margin-bottom: 6px;
    }

    .comment-actions {
      display: flex;
      gap: 16px;

      .action-btn {
        display: flex;
        align-items: center;
        gap: 3px;
        font-size: 11px;
        color: #8e8e93;
        cursor: pointer;

        &.delete {
          color: #ff3b30;
        }

        &:active {
          opacity: 0.7;
        }
      }
    }
  }

  .nested-replies {
    margin-top: 8px;
    padding-left: 4px;
  }
}
</style>
