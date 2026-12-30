import { Button, Form, Input } from 'antd'
import { useMutation } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { authApi } from '../../api/auth'
import { useAuth } from '../../auth/AuthContext'
import { PageHeader } from '../../components/PageHeader'
import type { ApiError } from '../../types/api'
import type { RegisterPayload } from '../../types/user'
import { showFormError } from '../../utils/error'
import { confirmPasswordRules, emailRules, nameRules, passwordRules, phoneRules } from '../../utils/validation'

export function RegisterPage() {
  const { setSession } = useAuth()
  const [form] = Form.useForm<RegisterPayload>()

  const register = useMutation({
    mutationFn: authApi.register,
    onSuccess: setSession,
    onError: (e) => {
      const error = e as unknown as ApiError
      // UC-01: email trùng thì giữ lại dữ liệu đã nhập, trừ mật khẩu.
      if (error.code === 'MSG-02') {
        form.resetFields(['password', 'confirmPassword'])
        form.setFields([{ name: 'email', errors: [error.message] }])
        return
      }
      showFormError(form, e)
    },
  })

  return (
    <div className="panel form-narrow">
      <PageHeader title="Đăng ký tài khoản" />
      <Form form={form} layout="vertical" requiredMark={false} onFinish={(v) => register.mutate(v)}>
        <Form.Item name="fullName" label="Họ tên" rules={nameRules}>
          <Input autoComplete="name" />
        </Form.Item>
        <Form.Item name="email" label="Email" rules={emailRules}>
          <Input type="email" autoComplete="email" />
        </Form.Item>
        <Form.Item name="phone" label="Số điện thoại" rules={phoneRules}>
          <Input inputMode="tel" autoComplete="tel" />
        </Form.Item>
        <Form.Item name="password" label="Mật khẩu" rules={passwordRules} extra="Từ 8 ký tự, có cả chữ và số">
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Form.Item
          name="confirmPassword"
          label="Nhập lại mật khẩu"
          dependencies={['password']}
          rules={confirmPasswordRules('password')}
        >
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Button type="primary" htmlType="submit" block loading={register.isPending}>
          Đăng ký
        </Button>
      </Form>
      <p style={{ marginBottom: 0 }}>
        Đã có tài khoản? <Link to="/login">Đăng nhập</Link>
      </p>
    </div>
  )
}
