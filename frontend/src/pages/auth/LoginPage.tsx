import { Alert, Button, Card, Form, Input, Typography } from 'antd'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { useState } from 'react'
import { authApi } from '../../api/auth'
import { useAuth } from '../../auth/AuthContext'
import { landingPathForRole } from '../../auth/roleRedirect'
import { showApiError } from '../../utils/error'

export function LoginPage() {
  const { setSession } = useAuth()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const [loading, setLoading] = useState(false)

  return (
    <div style={{ maxWidth: 420, margin: '48px auto' }}>
      <Card title="Đăng nhập">
        <Form
          layout="vertical"
          onFinish={async (values) => {
            setLoading(true)
            try {
              const auth = await authApi.login(values)
              setSession(auth)
              const redirect = params.get('redirect')
              navigate(redirect || landingPathForRole(auth.user.role), { replace: true })
            } catch (e) {
              showApiError(e)
            } finally {
              setLoading(false)
            }
          }}
        >
          <Form.Item name="email" label="Email" rules={[{ required: true, type: 'email' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="password" label="Mật khẩu" rules={[{ required: true }]}>
            <Input.Password />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={loading}>
            Đăng nhập
          </Button>
        </Form>
        <Typography.Paragraph style={{ marginTop: 16 }}>
          <Link to="/quen-mat-khau">Quên mật khẩu?</Link>
          {' · '}
          <Link to="/dang-ky">Đăng ký</Link>
        </Typography.Paragraph>
        <Alert
          type="info"
          showIcon
          message="Demo: admin@eventhub.local / Admin@12345"
        />
      </Card>
    </div>
  )
}
