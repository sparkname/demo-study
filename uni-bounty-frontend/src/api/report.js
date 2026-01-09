import request from './request'

export const reportApi = {
    // 获取举报原因选项
    async getReasons(type = 'TASK') {
        return request.get('/report/reasons', { params: { type } })
    },

    // 提交举报
    async submit(data) {
        return request.post('/report', data)
    },

    // 获取我的举报记录
    async getMyReports() {
        return request.get('/report/my')
    },

    // 获取举报列表（管理员）
    async getList(params) {
        return request.get('/report/list', { params })
    },

    // 处理举报（管理员）
    async handle(reportId, data) {
        return request.post(`/report/${reportId}/handle`, data)
    }
}
