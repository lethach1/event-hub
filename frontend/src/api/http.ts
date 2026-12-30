import axios, { type AxiosError, type AxiosRequestConfig } from 'axios'
import type { ApiError, ApiResponse, FieldError, WithMessage } from '../types/api'
import { clearAuth, getToken } from '../auth/storage'

const UNAUTHENTICATED_URLS = ['/auth/login', '/auth/register', '/auth/forgot-password', '/auth/reset-password']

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
  (response) => response,
  async (error: AxiosError<ApiResponse<unknown> | Blob>) => {
    const status = error.response?.status
    const isAuthCall = UNAUTHENTICATED_URLS.some((url) => error.config?.url?.startsWith(url))
    if (status === 401 && !isAuthCall) {
      clearAuth()
      const { pathname, search } = window.location
      if (pathname !== '/login') {
        window.location.assign(`/login?redirect=${encodeURIComponent(pathname + search)}`)
      }
    }
    const body = await readErrorBody(error.response?.data)
    const err: ApiError = {
      code: body?.code ?? undefined,
      message: body?.message || fallbackMessage(status),
      status,
      fieldErrors: fieldErrorsOf(body?.data),
      data: body?.data,
    }
    return Promise.reject(err)
  },
)

/** Khi tải file, phần thân lỗi về dưới dạng Blob nên phải đọc lại thành JSON. */
async function readErrorBody(data?: ApiResponse<unknown> | Blob): Promise<ApiResponse<unknown> | undefined> {
  if (!(data instanceof Blob)) return typeof data === 'object' ? data : undefined
  try {
    return JSON.parse(await data.text()) as ApiResponse<unknown>
  } catch {
    return undefined
  }
}

function fieldErrorsOf(data: unknown): FieldError[] | undefined {
  const errors = (data as { errors?: FieldError[] } | null | undefined)?.errors
  return Array.isArray(errors) && errors.length > 0 ? errors : undefined
}

function fallbackMessage(status?: number): string {
  return status ? 'Có lỗi xảy ra, vui lòng thử lại' : 'Không kết nối được máy chủ, vui lòng thử lại'
}

export async function apiGet<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
  const res = await http.get<ApiResponse<T>>(url, config)
  return res.data.data
}

export async function apiPost<T>(url: string, body?: unknown, config?: AxiosRequestConfig): Promise<T> {
  const res = await http.post<ApiResponse<T>>(url, body, config)
  return res.data.data
}

export async function apiPostWithMessage<T>(url: string, body?: unknown): Promise<WithMessage<T>> {
  const res = await http.post<ApiResponse<T>>(url, body)
  return { data: res.data.data, message: res.data.message ?? undefined }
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
