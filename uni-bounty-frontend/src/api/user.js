import request from './request'
import { mockService } from '@/mock'

// 是否使用 Mock（设为 false 连接真实后端）
const USE_MOCK = false

export const userApi = {
  // 发送验证码（模拟，实际后端可能没有该接口）
  async sendSms(phone, type = 'LOGIN') {
    // 暂时模拟成功（后端可能无此接口，测试时直接用123456）
    await new Promise(r => setTimeout(r, 300))
    return { code: 200, message: '验证码已发送（测试：123456）' }
  },

  // 手机号登录 - 通过手机号查找用户进行登录
  async login(data) {
    if (USE_MOCK) {
      return mockService.login(data.phone, data.code)
    }
    // 对于手机号登录，先使用密码登录接口模拟
    // 默认密码为 123456
    return request.post('/user/login', null, {
      params: {
        username: data.phone,
        password: data.code || '123456'
      }
    })
  },

  // 账号密码登录
  async loginByPassword(data) {
    return request.post('/user/login', null, {
      params: { username: data.username, password: data.password }
    })
  },

  // 获取用户信息
  async getProfile() {
    if (USE_MOCK) {
      return mockService.getProfile()
    }
    return request.get('/user/profile')
  },

  // 修改用户信息
  updateProfile(data) {
    return request.put('/user/profile', data)
  },

  // 更新头像URL（先通过 uploadApi.uploadImage 上传获取URL）
  async updateAvatar(avatarUrl) {
    return request.post('/user/avatar/update', { avatarUrl })
  },

  // 获取用户信息（根据ID）
  async getUserById(userId) {
    return request.get(`/user/${userId}`)
  },

  // 获取用户发布的任务
  async getPublishedTasks(userId) {
    return request.get(`/user/${userId}/published`)
  },

  // 获取用户接单的任务
  async getGrabbedTasks(userId) {
    return request.get(`/user/${userId}/grabbed`)
  },

  // 注册
  async register(data) {
    return request.post('/user/register', data)
  },

  // 获取邀请码
  async getInviteCode() {
    return request.get('/user/invite-code')
  },

  // 获取邀请统计
  async getInviteStats() {
    return request.get('/user/invite-stats')
  },

  // 获取邀请记录
  async getInviteRecords() {
    return request.get('/user/invite-records')
  },

  // 获取信用分信息
  async getCreditInfo() {
    return request.get('/user/credit')
  },

  // 获取信用分历史
  async getCreditHistory(limit = 20) {
    return request.get('/user/credit-history', { params: { limit } })
  }
}
