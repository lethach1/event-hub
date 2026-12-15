import { formatVnd } from '../utils/format'

export function MoneyText({ value }: { value?: number | null }) {
  return <span>{formatVnd(value)}</span>
}
