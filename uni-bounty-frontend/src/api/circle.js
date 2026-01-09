/**
 * 🛡️ 社区圈子 API
 */
import request from './request'

/**
 * 获取帖子列表
 * @param {Object} params - { page, size, type }
 */
export function getPostList(params = {}) {
    return request({
        url: '/circle/posts',
        method: 'get',
        params: {
            page: params.page || 1,
            size: params.size || 10,
            type: params.type
        }
    })
}

/**
 * 获取帖子详情
 * @param {number} id - 帖子ID
 */
export function getPostDetail(id) {
    return request({
        url: `/circle/posts/${id}`,
        method: 'get'
    })
}

/**
 * 发布帖子
 * @param {Object} post - { type, title, content, images, location, itemType, contact }
 */
export function createPost(post) {
    return request({
        url: '/circle/posts',
        method: 'post',
        data: post
    })
}

/**
 * 更新帖子
 * @param {number} id - 帖子ID
 * @param {Object} post - 更新数据
 */
export function updatePost(id, post) {
    return request({
        url: `/circle/posts/${id}`,
        method: 'put',
        data: post
    })
}

/**
 * 删除帖子
 * @param {number} id - 帖子ID
 */
export function deletePost(id) {
    return request({
        url: `/circle/posts/${id}`,
        method: 'delete'
    })
}

/**
 * 标记帖子为已解决
 * @param {number} id - 帖子ID
 */
export function resolvePost(id) {
    return request({
        url: `/circle/posts/${id}/resolve`,
        method: 'post'
    })
}

/**
 * 点赞/取消点赞
 * @param {number} id - 帖子ID
 */
export function toggleLike(id) {
    return request({
        url: `/circle/posts/${id}/like`,
        method: 'post'
    })
}

/**
 * 获取评论列表
 * @param {number} postId - 帖子ID
 */
export function getComments(postId) {
    return request({
        url: `/circle/posts/${postId}/comments`,
        method: 'get'
    })
}

/**
 * 添加评论
 * @param {number} postId - 帖子ID
 * @param {Object} data - { content, parentId, replyToUserId }
 */
export function addComment(postId, data) {
    return request({
        url: `/circle/posts/${postId}/comments`,
        method: 'post',
        data
    })
}

/**
 * 获取我的帖子
 */
export function getMyPosts() {
    return request({
        url: '/circle/my/posts',
        method: 'get'
    })
}

/**
 * 获取帖子类型列表
 */
export function getTypes() {
    return request({
        url: '/circle/types',
        method: 'get'
    })
}

/**
 * 获取帖子统计
 */
export function getStats() {
    return request({
        url: '/circle/stats',
        method: 'get'
    })
}

// 帖子类型常量
export const POST_TYPES = {
    LOST_FOUND: { value: 'LOST_FOUND', label: '失物招领', icon: '🔍', color: '#3b82f6' },
    WARNING: { value: 'WARNING', label: '避雷/红黑榜', icon: '⚠️', color: '#ef4444' },
    EXPERIENCE: { value: 'EXPERIENCE', label: '经验分享', icon: '💡', color: '#10b981' }
}

// 帖子状态常量
export const POST_STATUS = {
    ACTIVE: { value: 0, label: '有效', color: '#10b981' },
    RESOLVED: { value: 1, label: '已解决', color: '#6b7280' },
    DELETED: { value: 2, label: '已删除', color: '#ef4444' }
}
