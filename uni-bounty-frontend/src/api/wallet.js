import request from './request'

export const walletApi = {
  // 获取钱包信息
  getInfo() {
    return request.get('/wallet/info')
  },

  // 提现
  withdraw(data) {
    return request.post('/wallet/withdraw', data)
  },

  // 交易记录
  getTransactions(params) {
    return request.get('/wallet/transactions', { params })
  }
}
