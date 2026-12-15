import { Typography } from 'antd'
import type { ReactNode } from 'react'

export function PageHeader({
  title,
  extra,
  subtitle,
}: {
  title: string
  subtitle?: string
  extra?: ReactNode
}) {
  return (
    <div style={{ display: 'flex', justifyContent: 'space-between', gap: 16, marginBottom: 16, flexWrap: 'wrap' }}>
      <div>
        <Typography.Title level={3} style={{ margin: 0 }}>
          {title}
        </Typography.Title>
        {subtitle ? (
          <Typography.Text type="secondary">{subtitle}</Typography.Text>
        ) : null}
      </div>
      {extra}
    </div>
  )
}
