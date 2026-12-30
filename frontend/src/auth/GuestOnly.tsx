import { Navigate, useSearchParams } from 'react-router-dom'
import { useAuth } from './AuthContext'
import { safeRedirect } from './redirect'

/**
 * Trang chỉ dành cho khách. Đăng nhập xong thì chính nơi này chuyển trang: nếu trang đăng nhập tự gọi navigate,
 * phiên mới render trước khi URL đổi nên lệnh chuyển ở đây ghi đè và làm mất `redirect`.
 */
export function GuestOnly({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, landingPath } = useAuth()
  const [params] = useSearchParams()
  if (isAuthenticated) {
    return <Navigate to={safeRedirect(params.get('redirect')) ?? landingPath} replace />
  }
  return children
}
