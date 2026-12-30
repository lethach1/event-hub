import { DatePicker } from 'antd'
import { parseDay } from '../utils/datetime'

const DAY = 'YYYY-MM-DD'

/** Khoảng ngày theo giờ Việt Nam, lưu trên URL dạng YYYY-MM-DD, gồm cả ngày cuối. */
export function DateRangeFilter({
  from,
  to,
  onChange,
}: {
  from?: string
  to?: string
  onChange: (range: { from?: string; to?: string }) => void
}) {
  return (
    <DatePicker.RangePicker
      format="DD/MM/YYYY"
      allowEmpty={[true, true]}
      value={[parseDay(from) ?? null, parseDay(to) ?? null]}
      onChange={(range) => onChange({ from: range?.[0]?.format(DAY), to: range?.[1]?.format(DAY) })}
    />
  )
}
