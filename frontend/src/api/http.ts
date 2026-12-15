import axios, { type AxiosError, type AxiosRequestConfig } from 'axios'
import type { ApiError, ApiResponse } from '../types/api'
import { clearAuth, getToken } from '../auth/storage'

export const http = axios.create({
  baseURL: '/api/v1',
  timeout: 30000,
})

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const payload = response.data as ApiResponse<unknown> | Blob | ArrayBuffer
    if (payload instanceof Blob || payload instanceof ArrayBuffer) {
      return response
    }
    if (payload && typeof payload === 'object' && 'success' in payload && payload.success === false) {
      const err: ApiError = {
        code: payload.code ?? undefined,
        message: payload.message || 'Có lỗi xảy ra',
        status: response.status,
      }
      return Promise.reject(err)
    }
    return response
  },
  (error: AxiosError<ApiResponse<unknown>>) => {
    const status = error.response?.status
    if (status === 401) {
      clearAuth()
      const redirect = encodeURIComponent(window.location.pathname + window.location.search)
      if (!window.location.pathname.startsWith('/dang-nhap')) {
        window.location.assign(`/dang-nhap?redirect=${redirect}`)
      }
    }
    const data = error.response?.data
    const err: ApiError = {
      code: data?.code ?? undefined,
      message: data?.message || error.message || 'Không thể kết nối máy chủ',
      status,
    }
    return Promise.reject(err)
  },
)

export async function apiGet<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
  const res = await http.get<ApiResponse<T>>(url, config)
  return res.data.data
}

export async function apiPost<T>(url: string, body?: unknown, config?: AxiosRequestConfig): Promise<T> {
  const res = await http.post<ApiResponse<T>>(url, body, config)
  return res.data.data
}

export async function apiPut<T>(url: string, body?: unknown, config?: AxiosRequestConfig): Promise<T> {
  const res = await http.put<ApiResponse<T>>(url, body, config)
  return res.data.data
}

export async function apiPatch<T>(url: string, body?: unknown, config?: AxiosRequestConfig): Promise<T> {
  const res = await http.patch<ApiResponse<T>>(url, body, config)
  return res.data.data
}

export async function apiDelete<T = void>(url: string, config?: AxiosRequestConfig): Promise<T> {
  const res = await http.delete<ApiResponse<T>>(url, config)
  return res.data.data
}

export async function apiBlob(url: string, config?: AxiosRequestConfig): Promise<Blob> {
  const res = await http.get(url, { ...config, responseType: 'blob' })
  return res.data as Blob
}
