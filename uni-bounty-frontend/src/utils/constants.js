// 默认头像 - 使用 Data URI 确保始终可用
export const DEFAULT_AVATAR = 'data:image/svg+xml;base64,PHN2ZyB4bWxucz0iaHR0cDovL3d3dy53My5vcmcvMjAwMC9zdmciIHdpZHRoPSIxMDAiIGhlaWdodD0iMTAwIiB2aWV3Qm94PSIwIDAgMTAwIDEwMCI+CiAgPGNpcmNsZSBjeD0iNTAiIGN5PSI1MCIgcj0iNTAiIGZpbGw9IiNFOEU4RTgiLz4KICA8Y2lyY2xlIGN4PSI1MCIgY3k9IjM4IiByPSIxOCIgZmlsbD0iI0JEQkRCRCIvPgogIDxlbGxpcHNlIGN4PSI1MCIgY3k9Ijg1IiByeD0iMzAiIHJ5PSIyNSIgZmlsbD0iI0JEQkRCRCIvPgo8L3N2Zz4='

// 获取安全的头像 URL
export function getSafeAvatar(avatar) {
  if (!avatar || avatar === 'null' || avatar === 'undefined') {
    return DEFAULT_AVATAR
  }
  return avatar
}

// 任务分类
export const TASK_CATEGORIES = [
  { value: 'EXPRESS', label: '快递代取', icon: '📦' },
  { value: 'TAKEOUT', label: '外卖代拿', icon: '🍜' },
  { value: 'PRINT', label: '打印文件', icon: '🖨️' },
  { value: 'PURCHASE', label: '代购代买', icon: '🛒' },
  { value: 'STUDY', label: '学习辅导', icon: '📚' },
  { value: 'OTHER', label: '其他帮助', icon: '🤝' }
]

// 订单状态
export const ORDER_STATUS = {
  IN_PROGRESS: { label: '进行中', color: '#FF9800' },
  COMPLETED: { label: '已完成', color: '#4CAF50' },
  CANCELLED: { label: '已取消', color: '#999' }
}

// 任务状态
export const TASK_STATUS = {
  PUBLISHED: { label: '待接单', color: '#4CAF50' },
  CLAIMED: { label: '已被抢', color: '#FF5722' },
  COMPLETED: { label: '已完成', color: '#999' },
  CANCELLED: { label: '已取消', color: '#999' }
}

// 消息类型
export const MESSAGE_TYPE = {
  TASK: { label: '任务', icon: '📋' },
  ORDER: { label: '订单', icon: '📦' },
  SYSTEM: { label: '系统', icon: '🔔' },
  WALLET: { label: '钱包', icon: '💰' }
}

// 赏金范围
export const BOUNTY_RANGE = {
  min: 1,
  max: 200,
  step: 1,
  default: 5
}

// API 状态码
export const API_CODE = {
  SUCCESS: 200,
  UNAUTHORIZED: 401,
  FORBIDDEN: 403,
  NOT_FOUND: 404,
  RATE_LIMITED: 429,
  SERVER_ERROR: 500
}

// 本地存储 Key
export const STORAGE_KEYS = {
  TOKEN: 'token',
  USER_INFO: 'userInfo',
  SEARCH_HISTORY: 'searchHistory'
}
