import axios, { type AxiosInstance, type AxiosRequestConfig, type AxiosResponse } from 'axios'
import type { ApiResponse } from '@/types'

const BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api'

const httpClient: AxiosInstance = axios.create({
  baseURL: BASE_URL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
})

httpClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('access_token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

httpClient.interceptors.response.use(
  (response: AxiosResponse<ApiResponse>) => {
    const data = response.data
    if (data.code && data.code !== 200) {
      return Promise.reject(new Error(data.message || '请求失败'))
    }
    return response
  },
  async (error) => {
    if (error.response?.status === 401) {
      const refreshToken = localStorage.getItem('refresh_token')
      if (refreshToken && !error.config._retry) {
        error.config._retry = true
        try {
          const res = await axios.post(`${BASE_URL}/auth/refresh`, {
            refreshToken,
          })
          const { accessToken, refreshToken: newRefresh } = res.data.data
          localStorage.setItem('access_token', accessToken)
          localStorage.setItem('refresh_token', newRefresh)
          error.config.headers.Authorization = `Bearer ${accessToken}`
          return httpClient(error.config)
        } catch {
          localStorage.removeItem('access_token')
          localStorage.removeItem('refresh_token')
          window.location.href = '/login'
        }
      } else {
        localStorage.removeItem('access_token')
        localStorage.removeItem('refresh_token')
        window.location.href = '/login'
      }
    }

    if (error.response?.status === 503) {
      console.warn('服务降级中，部分功能不可用')
    }

    const message = error.response?.data?.message || error.message || '网络请求失败'
    return Promise.reject(new Error(message))
  }
)

export async function get<T = any>(url: string, config?: AxiosRequestConfig): Promise<T> {
  const res = await httpClient.get<ApiResponse<T>>(url, config)
  return res.data.data
}

export async function post<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
  const res = await httpClient.post<ApiResponse<T>>(url, data, config)
  return res.data.data
}

export async function put<T = any>(url: string, data?: any, config?: AxiosRequestConfig): Promise<T> {
  const res = await httpClient.put<ApiResponse<T>>(url, data, config)
  return res.data.data
}

export async function del<T = any>(url: string, config?: AxiosRequestConfig): Promise<T> {
  const res = await httpClient.delete<ApiResponse<T>>(url, config)
  return res.data.data
}

export default httpClient
