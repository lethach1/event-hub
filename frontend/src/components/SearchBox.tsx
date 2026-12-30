import { Input } from 'antd'

/** Ô tìm kiếm gắn với giá trị trên URL. */
export function SearchBox({
  value,
  placeholder,
  onSearch,
}: {
  value?: string
  placeholder: string
  onSearch: (value: string) => void
}) {
  return (
    <Input.Search
      key={value ?? ''}
      defaultValue={value}
      placeholder={placeholder}
      allowClear
      onSearch={(next) => onSearch(next.trim())}
      style={{ width: 300, maxWidth: '100%' }}
    />
  )
}
