export const phoneRule = {
  pattern: /^0\d{9}$/,
  message: 'SĐT dạng 0xxxxxxxxx',
}

export const passwordRule = {
  pattern: /^(?=.*[A-Za-z])(?=.*\d).{8,}$/,
  message: 'Mật khẩu ≥8 ký tự, có chữ và số',
}
