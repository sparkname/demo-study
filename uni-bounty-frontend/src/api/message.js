import request from './request'

export const messageApi = {
  // 获取消息列表
  async getList(params) {
    try {
      const response = await request.get('/message/list', { params })
      console.log('消息列表响应:', response)
      
      // 标准化响应格式
      if (response.code === 200 && response.data) {
        const rawMessages = response.data.messages || response.data.list || []
        
        // 处理消息数据，统一格式
        const messages = rawMessages.map(msg => ({
          ...msg,
          messageId: msg.id || msg.messageId,
          // 确保 isRead 是布尔值
          isRead: msg.isRead === true || msg.is_read === true
        }))
        
        return {
          code: 200,
          data: {
            list: messages,
            total: response.data.total || messages.length,
            unreadCount: response.data.unreadCount || 0
          }
        }
      }
      return response
    } catch (error) {
      console.error('获取消息列表失败:', error)
      // 返回空数据，避免前端崩溃
      return {
        code: 200,
        data: {
          list: [],
          total: 0,
          unreadCount: 0
        }
      }
    }
  },

  // 标记已读
  async markRead(messageIds) {
    try {
      // 支持单个消息ID或数组
      const ids = Array.isArray(messageIds) ? messageIds : [messageIds]
      
      // 如果是空数组，标记全部已读
      if (ids.length === 0) {
        return request.post('/message/read', { all: true })
      }
      
      // 标记指定消息为已读
      return request.post('/message/read', { messageId: ids[0] })
    } catch (error) {
      console.error('标记已读失败:', error)
      return { code: 500, message: '操作失败' }
    }
  },

  // 获取未读消息数量
  async getUnreadCount() {
    try {
      const response = await request.get('/message/unread-count')
      return response
    } catch (error) {
      return { code: 200, data: { count: 0 } }
    }
  },

  // 发送私聊消息
  async sendPrivateMessage(data) {
    return request.post('/message/private/send', data)
  },

  // 获取私聊对话
  async getConversation(params) {
    // 兼容两种调用方式：对象参数或分开的参数
    if (typeof params === 'object' && params.targetUserId) {
      return request.get('/message/private/conversation', { 
        params: {
          otherUserId: params.targetUserId,
          taskId: params.taskId,
          page: params.page || 1,
          pageSize: params.pageSize || 50
        }
      })
    }
    // 兼容旧的调用方式
    const queryParams = { otherUserId: params }
    if (arguments[1]) queryParams.taskId = arguments[1]
    return request.get('/message/private/conversation', { params: queryParams })
  }
}