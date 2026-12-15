import { Button, Empty } from 'antd'

export function EmptyState({
  description = 'Không tìm thấy dữ liệu phù hợp',
  actionLabel,
  onAction,
}: {
  description?: string
  actionLabel?: string
  onAction?: () => void
}) {
  return (
    <Empty description={description}>
      {actionLabel && onAction ? (
        <Button type="primary" onClick={onAction}>
          {actionLabel}
        </Button>
      ) : null}
    </Empty>
  )
}
