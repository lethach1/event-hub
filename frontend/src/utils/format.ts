export function formatVnd(value?: number | null): string {
  if (value == null) return '0đ'
  if (value === 0) return 'Miễn phí'
  return `${new Intl.NumberFormat('vi-VN').format(value)}đ`
}

export function formatNumber(value?: number | null): string {
  if (value == null) return '0'
  return new Intl.NumberFormat('vi-VN').format(value)
}
