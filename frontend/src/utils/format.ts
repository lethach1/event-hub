export function formatVnd(value?: number | null): string {
  if (value == null) return '0đ'
  return `${new Intl.NumberFormat('vi-VN').format(value)}đ`
}

/** Giá vé: 0đ hiển thị là "Miễn phí". Không dùng cho số thu, chi, phạt. */
export function formatPrice(value?: number | null): string {
  return value ? formatVnd(value) : 'Miễn phí'
}

/** Tỷ lệ 0..1 do server trả về. */
export function formatPercent(value?: number | null): string {
  return value == null ? '—' : `${new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 1 }).format(value * 100)}%`
}

export function formatNumber(value?: number | null): string {
  if (value == null) return '0'
  return new Intl.NumberFormat('vi-VN').format(value)
}
