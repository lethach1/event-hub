import { Alert, Button, Form, Input } from 'antd'
import { useMutation } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { authApi } from '../../api/auth'
import { PageHeader } from '../../components/PageHeader'
import { showFormError } from '../../utils/error'
import { emailRules } from '../../utils/validation'

export function ForgotPasswordPage() {
  const [form] = Form.useForm<{ email: string }>()
  const send = useMutation({
    mutationFn: authApi.forgotPassword,
    onError: (e) => showFormError(form, e),
  })

  return (
    <div className="panel form-narrow">
      <PageHeader title="Quên mật khẩu" />
      {send.isSuccess ? (
        <Alert
          type="info"
          showIcon
          title="Nếu email tồn tại, hướng dẫn đặt lại mật khẩu đã được gửi"
          description="Link đặt lại có hạn 60 phút và chỉ dùng được một lần."
        />
      ) : (
        <Form form={form} layout="vertical" requiredMark={false} onFinish={(v) => send.mutate(v.email)}>
          <Form.Item name="email" label="Email đã đăng ký" rules={emailRules}>
            <Input type="email" autoComplete="email" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block loading={send.isPending}>
            Gửi link đặt lại
          </Button>
        </Form>
      )}
      <p style={{ marginBottom: 0 }}>
        <Link to="/login">Quay lại đăng nhập</Link>
      </p>
    </div>
  )
}
