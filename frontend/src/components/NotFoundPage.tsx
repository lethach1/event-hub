import { Button, Result } from 'antd'
import { Link } from 'react-router-dom'

export function NotFoundPage({ message = 'Trang không tồn tại hoặc đã được gỡ.' }: { message?: string }) {
  return (
    <Result
      status="404"
      title="Không tìm thấy"
      subTitle={message}
      extra={
        <Link to="/">
          <Button type="primary">Về trang chủ</Button>
        </Link>
      }
    />
  )
}
