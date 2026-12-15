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

export function hoursUntil(value?: string | null): number | null {
  if (!value) return null
  return dayjs(value).diff(dayjs(), 'hour', true)
}

export { dayjs, TZ }
