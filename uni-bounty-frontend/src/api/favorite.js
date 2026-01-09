import request from './request'

export const favoriteApi = {
    // 收藏/取消收藏任务
    async toggle(taskId) {
        return request.post(`/favorite/${taskId}`)
    },

    // 检查任务是否已收藏
    async check(taskId) {
        return request.get(`/favorite/${taskId}/check`)
    },

    // 获取我的收藏列表
    async getList() {
        return request.get('/favorite/list')
    },

    // 获取收藏数量
    async getCount() {
        return request.get('/favorite/count')
    }
}
