import { Alert, Button, Descriptions, Form, Input, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { meApi } from '../../api/me'
import { useAuth } from '../../auth/AuthContext'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import type { ChangePasswordPayload, UpdateProfilePayload, UserProfile } from '../../types/user'
import { formatDate, isBlocked } from '../../utils/datetime'
import { showFormError } from '../../utils/error'
import { roleLabels } from '../../utils/labels'
import { confirmPasswordRules, nameRules, passwordRules, phoneRules } from '../../utils/validation'

export function ProfilePage() {
  const query = useQuery({ queryKey: ['me'], queryFn: meApi.get })
  return (
    <div style={{ maxWidth: 600 }}>
      <PageHeader title="Hồ sơ cá nhân" />
      <PageState query={query}>
        {(user) => (
          <div style={{ display: 'grid', gap: 24 }}>
            <ProfileForm user={user} />
            <PasswordForm />
          </div>
        )}
      </PageState>
    </div>
  )
}

function ProfileForm({ user }: { user: UserProfile }) {
  const { updateUser } = useAuth()
  const queryClient = useQueryClient()
  const [form] = Form.useForm<UpdateProfilePayload>()

  const update = useMutation({
    mutationFn: meApi.update,
    onSuccess: (next) => {
      updateUser(next)
      queryClient.setQueryData(['me'], next)
      message.success('Đã lưu')
    },
    onError: (e) => showFormError(form, e),
  })

  return (
    <section className="panel">
      <h2 className="section-title">Thông tin</h2>
      {isBlocked(user.blockedUntil) ? (
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16 }}
          title={`Tạm khóa đăng ký sự kiện miễn phí đến ngày ${formatDate(user.blockedUntil)}`}
          description="Do vắng mặt nhiều lần. Vé đã có vẫn dùng bình thường."
        />
      ) : null}
      <Descriptions
        column={1}
        size="small"
        style={{ marginBottom: 16 }}
        items={[
          { key: 'email', label: 'Email', children: user.email },
          { key: 'role', label: 'Vai trò', children: roleLabels[user.role] },
          { key: 'reputation', label: 'Điểm uy tín', children: user.reputationPoint ?? 0 },
        ]}
      />
      <Form
        form={form}
        layout="vertical"
        requiredMark={false}
        initialValues={{ fullName: user.fullName, phone: user.phone }}
        onFinish={(v) => update.mutate(v)}
      >
        <Form.Item name="fullName" label="Họ tên" rules={nameRules}>
          <Input autoComplete="name" />
        </Form.Item>
        <Form.Item name="phone" label="Số điện thoại" rules={phoneRules}>
          <Input inputMode="tel" autoComplete="tel" />
        </Form.Item>
        <Button type="primary" htmlType="submit" loading={update.isPending}>
          Lưu
        </Button>
      </Form>
    </section>
  )
}

function PasswordForm() {
  const { setSession } = useAuth()
  const [form] = Form.useForm<ChangePasswordPayload>()

  const change = useMutation({
    mutationFn: meApi.changePassword,
    onSuccess: (auth) => {
      // Đổi mật khẩu làm mọi phiên cũ hết hiệu lực; dùng token mới để không bị đăng xuất.
      setSession(auth)
      form.resetFields()
      message.success('Đã đổi mật khẩu')
    },
    onError: (e) => showFormError(form, e),
  })

  return (
    <section className="panel">
      <h2 className="section-title">Đổi mật khẩu</h2>
      <Form form={form} layout="vertical" requiredMark={false} onFinish={(v) => change.mutate(v)}>
        <Form.Item
          name="currentPassword"
          label="Mật khẩu hiện tại"
          rules={[{ required: true, message: 'Nhập mật khẩu hiện tại' }]}
        >
          <Input.Password autoComplete="current-password" />
        </Form.Item>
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
        <Button htmlType="submit" loading={change.isPending}>
          Đổi mật khẩu
        </Button>
      </Form>
    </section>
  )
}
