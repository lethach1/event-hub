/** Hiển thị 1500000 thành 1.500.000 khi nhập tiền, giá trị vẫn là số. */
export const moneyInputProps = {
  step: 1000,
  suffix: 'đ',
  formatter: (value: number | string | undefined) => `${value ?? ''}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.'),
  parser: (text: string | undefined) => {
    const digits = (text ?? '').replace(/[^\d-]/g, '')
    return (digits === '' ? null : Number(digits)) as number
  },
}
