import { Button, Card, Form, Input, Result, Typography } from 'antd'
import { Link } from 'react-router-dom'
import { useState } from 'react'
import { authApi } from '../../api/auth'
import { showApiError } from '../../utils/error'

export function ForgotPasswordPage() {
  const [done, setDone] = useState(false)
  const [loading, setLoading] = useState(false)

  if (done) {
    return (
      <Result
        status="success"
        title="Đã gửi hướng dẫn"
        subTitle="Nếu email tồn tại, bạn sẽ nhận được link đặt lại mật khẩu."
        extra={
          <Link to="/dang-nhap">
            <Button type="primary">Về đăng nhập</Button>
          </Link>
        }
      />
    )
  }

  return (
    <div style={{ maxWidth: 420, margin: '48px auto' }}>
      <Card title="Quên mật khẩu">
        <Form
          layout="vertical"
          onFinish={async (values) => {
            setLoading(true)
            try {
              await authApi.forgotPassword(values.email)
              setDone(true)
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
          <Button type="primary" htmlType="submit" block loading={loading}>
            Gửi link đặt lại
          </Button>
        </Form>
        <Typography.Paragraph style={{ marginTop: 16 }}>
          <Link to="/dang-nhap">Quay lại đăng nhập</Link>
        </Typography.Paragraph>
      </Card>
    </div>
  )
}
