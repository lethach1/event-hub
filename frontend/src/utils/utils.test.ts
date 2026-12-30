import { describe, expect, it } from 'vitest'
import { dayRange, dayjs, formatDateTime, formatRemaining, toIso, toPicker } from './datetime'
import { formatPercent, formatPrice, formatVnd } from './format'
import { moneyInputProps } from './moneyInput'

describe('tiền', () => {
  it('chỉ giá vé mới hiện "Miễn phí"', () => {
    expect(formatPrice(0)).toBe('Miễn phí')
    expect(formatVnd(0)).toBe('0đ')
    expect(formatVnd(1500000)).toBe('1.500.000đ')
  })
  it('tỷ lệ 0..1 đổi sang phần trăm, chưa có dữ liệu thì gạch ngang', () => {
    expect(formatPercent(0.755)).toBe('75,5%')
    expect(formatPercent(null)).toBe('—')
  })
  it('ô nhập tiền đọc lại đúng số, kể cả số âm để báo lỗi', () => {
    expect(moneyInputProps.parser(moneyInputProps.formatter(1500000))).toBe(1500000)
    expect(moneyInputProps.parser('-5.000')).toBe(-5000)
    expect(moneyInputProps.parser('')).toBeNull()
  })
})

describe('thời gian', () => {
  it('hiển thị theo giờ Việt Nam', () => {
    expect(formatDateTime('2026-12-23T17:30:00Z')).toBe('24/12/2026 00:30')
  })
  it('DatePicker đi và về không lệch giờ', () => {
    const iso = '2026-12-23T17:30:00.000Z'
    expect(toPicker(iso)?.format('YYYY-MM-DD HH:mm')).toBe('2026-12-24 00:30')
    expect(toIso(toPicker(iso))).toBe(iso)
  })
  it('khoảng ngày gồm trọn ngày cuối', () => {
    expect(dayRange('2026-12-01', '2026-12-01')).toEqual({
      from: '2026-11-30T17:00:00.000Z',
      to: '2026-12-01T17:00:00.000Z',
    })
  })
  it('ngày sai định dạng trên URL thì bỏ qua', () => {
    expect(dayRange('abc', '2026-99-99')).toEqual({ from: undefined, to: undefined })
  })
  it('thời gian còn lại', () => {
    const now = dayjs('2026-12-23T00:00:00Z')
    expect(formatRemaining('2026-12-23T05:20:00Z', now)).toBe('5 giờ 20 phút')
    expect(formatRemaining('2026-12-25T03:00:00Z', now)).toBe('2 ngày 3 giờ')
    expect(formatRemaining('2026-12-22T23:00:00Z', now)).toBe('Đã hết hạn')
  })
})
