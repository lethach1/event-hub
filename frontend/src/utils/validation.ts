import type { FormRule } from 'antd'

// Quy tắc và câu báo lỗi theo bảng kiểm tra dữ liệu SRS mục 13.

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export const nameRules: FormRule[] = [
  { required: true, whitespace: true, message: 'Họ tên từ 2 đến 100 ký tự' },
  { min: 2, max: 100, message: 'Họ tên từ 2 đến 100 ký tự' },
]

export const emailRules: FormRule[] = [
  { required: true, message: 'Nhập email' },
  { pattern: EMAIL_PATTERN, message: 'Email không đúng định dạng' },
  { max: 150, message: 'Email tối đa 150 ký tự' },
]

export const phoneRules: FormRule[] = [
  { required: true, message: 'Nhập số điện thoại' },
  { pattern: /^0\d{9}$/, message: 'Số điện thoại gồm 10 chữ số, bắt đầu bằng 0' },
]

export const passwordRules: FormRule[] = [
  { required: true, message: 'Nhập mật khẩu' },
  { pattern: /^(?=.*\p{L})(?=.*\d).{8,}$/u, message: 'Mật khẩu từ 8 ký tự, có cả chữ và số' },
  { max: 72, message: 'Mật khẩu tối đa 72 ký tự' },
]

export function confirmPasswordRules(passwordField: string): FormRule[] {
  return [
    { required: true, message: 'Nhập lại mật khẩu' },
    ({ getFieldValue }) => ({
      validator: (_, value) =>
        !value || getFieldValue(passwordField) === value
          ? Promise.resolve()
          : Promise.reject(new Error('Hai mật khẩu chưa khớp')),
    }),
  ]
}
