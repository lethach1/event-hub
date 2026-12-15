import { Button, Card, Form, Input, Result } from 'antd'
import { Link, useParams } from 'react-router-dom'
import { useState } from 'react'
import { authApi } from '../../api/auth'
import { passwordRule } from '../../utils/validation'
import { showApiError } from '../../utils/error'

export function ResetPasswordPage() {
  const { token = '' } = useParams()
  const [done, setDone] = useState(false)
  const [loading, setLoading] = useState(false)

  if (done) {
    return (
      <Result
        status="success"
        title="Đặt lại mật khẩu thành công"
        extra={
          <Link to="/dang-nhap">
            <Button type="primary">Đăng nhập</Button>
          </Link>
        }
      />
    )
  }

  return (
    <div style={{ maxWidth: 420, margin: '48px auto' }}>
      <Card title="Đặt lại mật khẩu">
        <Form
          layout="vertical"
          onFinish={async (values) => {
            setLoading(true)
            try {
              await authApi.resetPassword(token, values.newPassword)
              setDone(true)
            } catch (e) {
              showApiError(e)
            } finally {
              setLoading(false)
            }
          }}
        >
          <Form.Item name="newPassword" label="Mật khẩu mới" rules={[{ required: true }, passwordRule]}>
            <Input.Password />
          </Form.Item>
          <Form.Item
            name="confirm"
            label="Nhập lại"
            dependencies={['newPassword']}
            rules={[
              { required: true },
              ({ getFieldValue }) => ({
                validator(_, value) {
                  if (!value || getFieldValue('newPassword') === value) return Promise.resolve()
                  return Promise.reject(new Error('Mật khẩu không khớp'))
                },
              }),
            ]}
          >
            <Input.Password />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={loading}>
            Lưu mật khẩu
          </Button>
        </Form>
      </Card>
    </div>
  )
}
