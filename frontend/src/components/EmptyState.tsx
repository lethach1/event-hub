import { Button, Empty } from 'antd'

export function EmptyState({
  description = 'Chưa có dữ liệu',
  actionLabel,
  onAction,
}: {
  description?: string
  actionLabel?: string
  onAction?: () => void
}) {
  return (
    <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description={description}>
      {actionLabel && onAction ? <Button onClick={onAction}>{actionLabel}</Button> : null}
    </Empty>
  )
}
