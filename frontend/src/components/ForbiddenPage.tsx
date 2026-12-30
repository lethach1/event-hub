import { Button, Result } from 'antd'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

export function ForbiddenPage() {
  const { landingPath } = useAuth()
  return (
    <Result
      status="403"
      title="Lỗi 403"
      subTitle="Bạn không có quyền truy cập trang này"
      extra={
        <Link to={landingPath}>
          <Button type="primary">Về trang của tôi</Button>
        </Link>
      }
    />
  )
}
