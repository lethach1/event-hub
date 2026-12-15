import { Button, Result } from 'antd'
import { Link } from 'react-router-dom'

export function ForbiddenPage() {
  return (
    <Result
      status="403"
      title="MSG-01"
      subTitle="Bạn không có quyền thực hiện thao tác này"
      extra={
        <Link to="/">
          <Button type="primary">Về trang chủ</Button>
        </Link>
      }
    />
  )
}
