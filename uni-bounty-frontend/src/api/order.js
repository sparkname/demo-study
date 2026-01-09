import request from './request'
import { mockService } from '@/mock'

// 是否使用 Mock（设为 false 连接真实后端）
const USE_MOCK = false

export const orderApi = {
  // 我的订单列表
  async getMyOrders(params) {
    if (USE_MOCK) {
      return mockService.getOrderList(params)
    }
    return request.get('/order/my', { params })
  },

  // 订单详情
  async getDetail(orderId) {
    if (USE_MOCK) {
      return mockService.getOrderDetail(orderId)
    }
    return request.get(`/order/${orderId}`)
  },

  // 确认完成
  complete(orderId, data) {
    return request.post(`/order/${orderId}/complete`, data)
  },

  // 评价订单
  review(orderId, data) {
    return request.post(`/order/${orderId}/review`, data)
  }
}
