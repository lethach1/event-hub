import { Button, Result, Spin } from 'antd'
import type { ReactNode } from 'react'
import type { UseQueryResult } from '@tanstack/react-query'
import type { ApiError } from '../types/api'
import { NotFoundPage } from './NotFoundPage'

/** Ba trạng thái chung của màn hình đọc dữ liệu: đang tải, không tìm thấy, lỗi (kèm thử lại). */
export function PageState<T>({
  query,
  notFound,
  children,
}: {
  query: Pick<UseQueryResult<T>, 'data' | 'error' | 'refetch' | 'isFetching'>
  notFound?: string
  children: (data: T) => ReactNode
}) {
  if (query.data !== undefined) return children(query.data)
  if (query.error) {
    const error = query.error as unknown as ApiError
    if (error.status === 404) return <NotFoundPage message={notFound} />
    return (
      <Result
        status="error"
        title="Không tải được dữ liệu"
        subTitle={error.message}
        extra={
          <Button type="primary" loading={query.isFetching} onClick={() => query.refetch()}>
            Thử lại
          </Button>
        }
      />
    )
  }
  return (
    <div style={{ padding: 48, textAlign: 'center' }}>
      <Spin size="large" aria-label="Đang tải" />
    </div>
  )
}
