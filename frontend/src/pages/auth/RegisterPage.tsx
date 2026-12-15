import { Button, Card, Form, Input, Typography } from 'antd'
import { Link, useNavigate } from 'react-router-dom'
import { useState } from 'react'
import { authApi } from '../../api/auth'
import { useAuth } from '../../auth/AuthContext'
import { passwordRule, phoneRule } from '../../utils/validation'
import { showApiError } from '../../utils/error'

export function RegisterPage() {
  const { setSession } = useAuth()
  const navigate = useNavigate()
  const [loading, setLoading] = useState(false)

  return (
    <div style={{ maxWidth: 480, margin: '48px auto' }}>
      <Card title="Đăng ký tài khoản">
        <Form
          layout="vertical"
          onFinish={async (values) => {
            setLoading(true)
            try {
              const { confirmPassword: _, ...payload } = values
              const auth = await authApi.register(payload)
              setSession(auth)
              navigate('/', { replace: true })
            } catch (e) {
              showApiError(e)
            } finally {
              setLoading(false)
            }
          }}
        >
          <Form.Item name="fullName" label="Họ tên" rules={[{ required: true, max: 100 }]}>
            <Input />
          </Form.Item>
          <Form.Item name="email" label="Email" rules={[{ required: true, type: 'email' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="phone" label="Số điện thoại" rules={[{ required: true }, phoneRule]}>
            <Input />
          </Form.Item>
          <Form.Item name="password" label="Mật khẩu" rules={[{ required: true }, passwordRule]}>
            <Input.Password />
          </Form.Item>
          <Form.Item
            name="confirmPassword"
            label="Nhập lại mật khẩu"
            dependencies={['password']}
            rules={[
              { required: true },
              ({ getFieldValue }) => ({
                validator(_, value) {
                  if (!value || getFieldValue('password') === value) return Promise.resolve()
                  return Promise.reject(new Error('Mật khẩu không khớp'))
                },
              }),
            ]}
          >
            <Input.Password />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={loading}>
            Đăng ký
          </Button>
        </Form>
        <Typography.Paragraph style={{ marginTop: 16 }}>
          Đã có tài khoản? <Link to="/dang-nhap">Đăng nhập</Link>
        </Typography.Paragraph>
      </Card>
    </div>
  )
}
