import { Spin } from 'antd'
import { Suspense } from 'react'
import { Outlet, useLocation } from 'react-router-dom'
import { ErrorBoundary } from '../components/ErrorBoundary'

/** Mỗi trang tải mã riêng; trong lúc tải vẫn giữ nguyên khung và menu. */
export function PageOutlet() {
  const { pathname } = useLocation()
  return (
    <Suspense
      fallback={
        <div style={{ padding: 48, textAlign: 'center' }}>
          <Spin size="large" aria-label="Đang tải" />
        </div>
      }
    >
      <ErrorBoundary key={pathname}>
        <Outlet />
      </ErrorBoundary>
    </Suspense>
  )
}
