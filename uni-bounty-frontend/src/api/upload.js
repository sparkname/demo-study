import request from './request'

export const uploadApi = {
  // 上传图片
  uploadImage(file, type = 'TASK', onProgress) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('type', type)
    
    return request.post('/upload/image', formData, {
      headers: {
        'Content-Type': 'multipart/form-data'
      },
      onUploadProgress: (progressEvent) => {
        if (onProgress) {
          const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total)
          onProgress(Math.min(percent, 95)) // 先到95%，等响应再到100%
        }
      }
    })
  }
}
