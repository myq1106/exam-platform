import axios from 'axios'
import { ElMessage } from 'element-plus'

// 开发环境经 vite 代理到后端；生产环境需将 /api 反代到后端
const service = axios.create({
  baseURL: '/api',
  timeout: 15000
})

service.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

service.interceptors.response.use(
  (response) => {
    // 文件下载（Excel 等）直接返回 Blob
    if (response.config.responseType === 'blob') {
      return response.data
    }
    const res = response.data
    if (res && res.code === 200) {
      return res.data
    }
    if (res && res.code === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
      ElMessage.error(res.message || '账号或密码错误')
      return Promise.reject(new Error(res.message || '未登录'))
    }
    ElMessage.error(res?.message || '请求失败')
    return Promise.reject(new Error(res?.message || '请求失败'))
  },
  (error) => {
    const status = error.response?.status
    const message = error.response?.data?.message || (status === 401 ? '登录已过期，请重新登录' : '网络错误')
    if (status === 401) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
      ElMessage.error(message)
    } else {
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

export default service
