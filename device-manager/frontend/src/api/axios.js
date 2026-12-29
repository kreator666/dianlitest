import axios from 'axios'
import { message } from 'antd'

// 创建 axios 实例：baseURL 可通过 VITE_API_BASE 覆盖（生产经 nginx 挂在 /dc/api 下）
const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 30000,
})

// 请求拦截器：自动带上 token
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截器：统一处理 code
request.interceptors.response.use(
  (response) => {
    // 文件流直接返回完整 response，由调用方处理
    if (response.config.responseType === 'blob') {
      return response
    }
    const body = response.data
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) {
        return body
      }
      // 未登录或登录过期：清 token 并跳转登录页
      if (body.code === 401) {
        localStorage.removeItem('token')
        message.error(body.msg || '登录已过期，请重新登录')
        if (window.location.pathname !== '/login') {
          window.location.href = '/login'
        }
        return Promise.reject(new Error(body.msg || '401'))
      }
      // 业务错误（含机位冲突 1001）：展示后端 msg 并 reject
      message.error(body.msg || '请求失败')
      return Promise.reject(new Error(body.msg || '请求失败'))
    }
    return body
  },
  (error) => {
    // blob 响应里的 JSON 错误（如导出失败）也要解析提示
    if (error.response && error.response.data instanceof Blob) {
      const reader = new FileReader()
      reader.onload = () => {
        try {
          const body = JSON.parse(reader.result)
          message.error(body.msg || '请求失败')
        } catch {
          message.error('请求失败')
        }
      }
      reader.readAsText(error.response.data)
    } else {
      message.error(error.response?.data?.msg || error.message || '网络异常')
    }
    return Promise.reject(error)
  }
)

export default request
