import { message, type FormInstance } from 'antd'
import type { ApiError } from '../types/api'

export function showApiError(err: unknown) {
  const e = err as ApiError
  message.error(e?.fieldErrors?.[0]?.message || e?.message || 'Có lỗi xảy ra')
}

/**
 * Đưa lỗi từng trường của server xuống ngay dưới ô nhập (SRS mục 13).
 * Lỗi không khớp ô nào trên form thì báo ở đầu trang.
 */
export function showFormError(form: FormInstance, err: unknown) {
  const { fieldErrors } = err as ApiError
  const known = new Set(Object.keys(form.getFieldsValue(true)))
  const mounted = (fieldErrors ?? []).filter((e) => known.has(e.field) || form.getFieldInstance(e.field))
  if (mounted.length === 0) {
    showApiError(err)
    return
  }
  form.setFields(mounted.map((e) => ({ name: e.field, errors: [e.message] })))
  form.scrollToField(mounted[0].field, { block: 'center' })
}
