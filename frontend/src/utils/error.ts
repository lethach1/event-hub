import { message } from 'antd'
import type { ApiError } from '../types/api'

export function showApiError(err: unknown) {
  const e = err as ApiError
  message.error(e?.message || 'Có lỗi xảy ra')
}
