import request from './request'
import { mockService } from '@/mock'

// 是否使用 Mock（设为 false 连接真实后端）
const USE_MOCK = false

export const taskApi = {
  // 获取任务列表
  async getList(params) {
    if (USE_MOCK) {
      return mockService.getTaskList(params)
    }
    return request.get('/task/list', { params })
  },

  // 获取任务详情
  async getDetail(taskId) {
    if (USE_MOCK) {
      return mockService.getTaskDetail(taskId)
    }
    return request.get(`/task/${taskId}`)
  },

  // 抢单
  async grab(taskId) {
    if (USE_MOCK) {
      return mockService.grabTask(taskId)
    }
    return request.post(`/task/${taskId}/grab`)
  },

  // 发布任务
  async publish(data) {
    if (USE_MOCK) {
      return mockService.publishTask(data)
    }
    return request.post('/task/publish', data)
  },

  // 取消任务
  cancel(taskId) {
    return request.post(`/task/${taskId}/cancel`)
  },

  // 删除任务记录（仅已完成/已取消的任务可删除）
  delete(taskId) {
    return request.post(`/task/${taskId}/delete`)
  },

  // 搜索任务
  async search(params) {
    if (USE_MOCK) {
      return mockService.searchTask(params.keyword)
    }
    return request.get('/search/task', { params })
  },

  // 热门搜索
  async getHotSearch() {
    if (USE_MOCK) {
      return mockService.getHotSearch()
    }
    return request.get('/search/hot')
  },

  // 获取任务评价列表
  async getReviews(taskId) {
    return request.get(`/task/${taskId}/reviews`)
  },

  // 发布评价
  async addReview(taskId, data) {
    return request.post(`/task/${taskId}/review`, data)
  },

  // 提交任务（接单者完成）
  async submit(taskId, data) {
    return request.post(`/task/${taskId}/submit`, data)
  },

  // 确认完成（发布者验收）
  async confirm(taskId) {
    return request.post(`/task/${taskId}/confirm`)
  },

  // 记录分享
  async shareTask(taskId, shareType) {
    return request.post(`/task/${taskId}/share`, null, { params: { shareType } })
  },

  // 获取分享链接
  async getShareLink(taskId) {
    return request.get(`/task/${taskId}/share/link`)
  },

  // 获取用户发布的任务
  async getMyPublished(params) {
    return request.get('/task/my/published', { params })
  },

  // 获取用户接单的任务
  async getMyGrabbed(params) {
    return request.get('/task/my/grabbed', { params })
  },

  // 获取用户任务统计信息（发布数、接单数、完成率）
  async getUserStats() {
    return request.get('/task/user/stats')
  },

  // 同步所有任务 Redis 状态（管理员/调试用）
  async syncRedisStatus() {
    return request.post('/task/admin/sync-redis')
  },

  // 重置单个任务 Redis 状态（管理员/调试用）
  async resetTaskRedisStatus(taskId) {
    return request.post(`/task/admin/reset-status/${taskId}`)
  },

  // ============ 评论相关 API ============

  // 获取任务评论列表
  async getComments(taskId, params = {}) {
    return request.get(`/task/${taskId}/comments`, { params })
  },

  // 获取任务评论数量
  async getCommentCount(taskId) {
    return request.get(`/task/${taskId}/comments/count`)
  },

  // 发表评论
  async addComment(taskId, data) {
    return request.post(`/task/${taskId}/comment`, data)
  },

  // 删除评论
  async deleteComment(commentId) {
    return request.delete(`/task/comment/${commentId}`)
  },

  // 点赞评论
  async likeComment(commentId) {
    return request.post(`/task/comment/${commentId}/like`)
  }
}
