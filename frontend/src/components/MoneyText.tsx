import { formatPrice, formatVnd } from '../utils/format'

/** Số tiền thu, chi, phạt: 0 hiển thị là "0đ". */
export function MoneyText({ value }: { value?: number | null }) {
  return <span className="money">{formatVnd(value)}</span>
}

/** Giá vé: 0 hiển thị là "Miễn phí". */
export function PriceText({ value }: { value?: number | null }) {
  return <span className="money">{formatPrice(value)}</span>
}
