import { Button, Form, Input, Result } from 'antd'
import { useMutation } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { authApi } from '../../api/auth'
import { PageHeader } from '../../components/PageHeader'
import type { ResetPasswordPayload } from '../../types/user'
import { showFormError } from '../../utils/error'
import { confirmPasswordRules, passwordRules } from '../../utils/validation'

export function ResetPasswordPage() {
  const { token = '' } = useParams()
  const [form] = Form.useForm<Omit<ResetPasswordPayload, 'token'>>()
  const reset = useMutation({
    mutationFn: authApi.resetPassword,
    onError: (e) => showFormError(form, e),
  })

  if (reset.isSuccess) {
    return (
      <Result
        status="success"
        title="Đã đặt lại mật khẩu"
        subTitle="Mời bạn đăng nhập bằng mật khẩu mới."
        extra={
          <Link to="/login">
            <Button type="primary">Đăng nhập</Button>
          </Link>
        }
      />
    )
  }

  return (
    <div className="panel form-narrow">
      <PageHeader title="Đặt lại mật khẩu" />
      <Form form={form} layout="vertical" requiredMark={false} onFinish={(v) => reset.mutate({ token, ...v })}>
        <Form.Item name="newPassword" label="Mật khẩu mới" rules={passwordRules} extra="Từ 8 ký tự, có cả chữ và số">
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Form.Item
          name="confirmPassword"
          label="Nhập lại mật khẩu mới"
          dependencies={['newPassword']}
          rules={confirmPasswordRules('newPassword')}
        >
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Button type="primary" htmlType="submit" block loading={reset.isPending}>
          Lưu mật khẩu
        </Button>
      </Form>
      <p style={{ marginBottom: 0 }}>
        <Link to="/forgot-password">Gửi lại link mới</Link>
      </p>
    </div>
  )
}
