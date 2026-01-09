import request from './request'

/**
 * 任务推荐 API
 */
export const recommendApi = {
    /**
     * 获取个性化推荐任务
     * @param {number} limit 推荐数量，默认10
     */
    getRecommendedTasks(limit = 10) {
        return request.get('/recommend/tasks', {
            params: { limit }
        })
    },

    /**
     * 获取热门任务（无需登录）
     * @param {number} limit 返回数量，默认10
     */
    getHotTasks(limit = 10) {
        return request.get('/recommend/hot', {
            params: { limit }
        })
    },

    /**
     * 记录用户行为
     * @param {number} taskId 任务ID
     * @param {string} behaviorType 行为类型: VIEW, CLICK, FAVORITE, GRAB, COMPLETE
     * @param {string} category 任务分类（可选）
     */
    recordBehavior(taskId, behaviorType, category = null) {
        return request.post('/recommend/behavior', {
            taskId,
            behaviorType,
            category
        })
    },

    /**
     * 获取用户偏好分析
     */
    getUserPreferences() {
        return request.get('/recommend/preferences')
    },

    /**
     * 刷新推荐缓存
     */
    refreshRecommendations() {
        return request.post('/recommend/refresh')
    }
}

// 行为类型常量
export const BEHAVIOR_TYPES = {
    VIEW: 'VIEW',
    CLICK: 'CLICK',
    FAVORITE: 'FAVORITE',
    GRAB: 'GRAB',
    COMPLETE: 'COMPLETE'
}
