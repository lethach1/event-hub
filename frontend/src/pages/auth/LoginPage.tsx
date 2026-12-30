import { Button, Form, Input } from 'antd'
import { useMutation } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { authApi } from '../../api/auth'
import { useAuth } from '../../auth/AuthContext'
import { PageHeader } from '../../components/PageHeader'
import type { LoginPayload } from '../../types/user'
import { showFormError } from '../../utils/error'

export function LoginPage() {
  const { setSession } = useAuth()
  const [form] = Form.useForm<LoginPayload>()

  const login = useMutation({
    mutationFn: authApi.login,
    onSuccess: setSession,
    onError: (e) => showFormError(form, e),
  })

  return (
    <div className="panel form-narrow">
      <PageHeader title="Đăng nhập" />
      <Form form={form} layout="vertical" requiredMark={false} onFinish={(v) => login.mutate(v)}>
        <Form.Item name="email" label="Email" rules={[{ required: true, message: 'Nhập email' }]}>
          <Input type="email" autoComplete="username" />
        </Form.Item>
        <Form.Item name="password" label="Mật khẩu" rules={[{ required: true, message: 'Nhập mật khẩu' }]}>
          <Input.Password autoComplete="current-password" />
        </Form.Item>
        <Button type="primary" htmlType="submit" block loading={login.isPending}>
          Đăng nhập
        </Button>
      </Form>
      <p style={{ marginBottom: 0 }}>
        <Link to="/forgot-password">Quên mật khẩu?</Link>
        {' · '}
        <Link to="/register">Tạo tài khoản</Link>
      </p>
    </div>
  )
}
