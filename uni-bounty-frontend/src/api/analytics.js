/**
 * 📊 数据分析 API
 */
import request from './request'

/**
 * 获取总览数据
 */
export function getOverview() {
    return request({
        url: '/analytics/overview',
        method: 'get'
    })
}

/**
 * 获取热力图数据
 */
export function getHeatmap() {
    return request({
        url: '/analytics/heatmap',
        method: 'get'
    })
}

/**
 * 获取转化漏斗数据
 * @param {string} period - 时间范围：today/7d/30d/90d/all
 */
export function getFunnel(period = '7d') {
    return request({
        url: '/analytics/funnel',
        method: 'get',
        params: { period }
    })
}

/**
 * 获取用户画像分布
 */
export function getUserPortrait() {
    return request({
        url: '/analytics/user-portrait',
        method: 'get'
    })
}

/**
 * 获取趋势数据
 * @param {string} period - 时间范围：7d/30d/90d
 * @param {string} metric - 指标：published/grabbed/completed
 */
export function getTrend(period = '7d', metric = 'published') {
    return request({
        url: '/analytics/trend',
        method: 'get',
        params: { period, metric }
    })
}

/**
 * 获取任务分类分布
 */
export function getCategoryDistribution() {
    return request({
        url: '/analytics/category',
        method: 'get'
    })
}

/**
 * Analytics 服务健康检查
 */
export function checkAnalyticsHealth() {
    return request({
        url: '/analytics/health',
        method: 'get'
    })
}
