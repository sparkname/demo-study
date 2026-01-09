/**
 * 🤖 AI 智能助手 API
 */
import request from './request'

/**
 * 智能定价建议
 * @param {Object} params - { description, startPoint, endPoint, category }
 */
export function suggestPricing(params) {
    return request({
        url: '/ai/pricing',
        method: 'post',
        data: params
    })
}

/**
 * NLP 自动填单
 * @param {string} text - 自然语言描述
 */
export function parseTask(text) {
    return request({
        url: '/ai/parse-task',
        method: 'post',
        data: { text }
    })
}

/**
 * 智能客服问答
 * @param {string} question - 用户问题
 * @param {string} conversationId - 对话ID（可选）
 */
export function chat(question, conversationId = null) {
    return request({
        url: '/ai/chat',
        method: 'post',
        data: { question, conversationId }
    })
}

/**
 * 获取常见问题列表
 */
export function getFaqList(category = null) {
    return request({
        url: '/ai/faq',
        method: 'get',
        params: { category }
    })
}

/**
 * AI 服务健康检查
 */
export function checkAiHealth() {
    return request({
        url: '/ai/health',
        method: 'get'
    })
}
