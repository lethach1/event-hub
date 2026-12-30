import type { ReactNode } from 'react'

export function PageHeader({
  title,
  extra,
  subtitle,
}: {
  title: ReactNode
  subtitle?: ReactNode
  extra?: ReactNode
}) {
  return (
    <div className="page-header">
      <div>
        <h1>{title}</h1>
        {subtitle ? <div className="muted">{subtitle}</div> : null}
      </div>
      {extra}
    </div>
  )
}
