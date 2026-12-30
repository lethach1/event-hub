import dayjs from 'dayjs'
import utc from 'dayjs/plugin/utc'
import timezone from 'dayjs/plugin/timezone'

dayjs.extend(utc)
dayjs.extend(timezone)

const TZ = 'Asia/Ho_Chi_Minh'

export function formatDateTime(value?: string | null, pattern = 'DD/MM/YYYY HH:mm'): string {
  if (!value) return '—'
  return dayjs(value).tz(TZ).format(pattern)
}

export function formatDate(value?: string | null): string {
  return formatDateTime(value, 'DD/MM/YYYY')
}

export function toIso(value: dayjs.Dayjs | null | undefined): string | undefined {
  if (!value) return undefined
  return value.tz(TZ, true).toISOString()
}

/** Giá trị cho DatePicker: hiển thị đúng giờ Việt Nam dù trình duyệt đặt múi giờ khác. */
export function toPicker(value?: string | null): dayjs.Dayjs | undefined {
  if (!value) return undefined
  return dayjs(dayjs(value).tz(TZ).format('YYYY-MM-DDTHH:mm:ss'))
}

/** Đầu ngày `from` đến đầu ngày kế tiếp của `to` (mốc cuối không tính), theo giờ Việt Nam. */
export function dayRange(from?: string, to?: string): { from?: string; to?: string } {
  return {
    from: toIso(parseDay(from)),
    to: toIso(parseDay(to)?.add(1, 'day')),
  }
}

/** Ngày lấy từ URL; sai định dạng thì coi như không lọc. */
export function parseDay(value?: string): dayjs.Dayjs | undefined {
  const day = value ? dayjs(value).startOf('day') : undefined
  return day?.format('YYYY-MM-DD') === value ? day : undefined
}

/** Còn trong thời gian khóa đăng ký, tính cả ngày cuối (UC-26). */
export function isBlocked(blockedUntil?: string | null): boolean {
  return blockedUntil != null && blockedUntil >= dayjs().tz(TZ).format('YYYY-MM-DD')
}

/** Thời gian còn lại dạng ngắn, vd "5 giờ 20 phút"; "Đã hết hạn" khi đã qua. */
export function formatRemaining(value?: string | null, now: dayjs.Dayjs = dayjs()): string {
  if (!value) return '—'
  const minutes = dayjs(value).diff(now, 'minute')
  if (minutes <= 0) return 'Đã hết hạn'
  const days = Math.floor(minutes / 1440)
  const hours = Math.floor((minutes % 1440) / 60)
  if (days > 0) return hours > 0 ? `${days} ngày ${hours} giờ` : `${days} ngày`
  if (hours > 0) return `${hours} giờ ${minutes % 60} phút`
  return `${minutes} phút`
}

export function hoursUntil(value?: string | null): number | null {
  if (!value) return null
  return dayjs(value).diff(dayjs(), 'hour', true)
}

export { dayjs, TZ }
