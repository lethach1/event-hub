import { Button, Card, Form, Input, Space, Typography, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { meApi } from '../../api/me'
import { useAuth } from '../../auth/AuthContext'
import { PageHeader } from '../../components/PageHeader'
import { passwordRule, phoneRule } from '../../utils/validation'
import { showApiError } from '../../utils/error'

export function ProfilePage() {
  const { updateUser } = useAuth()
  const qc = useQueryClient()
  const { data, isLoading } = useQuery({ queryKey: ['me'], queryFn: meApi.get })

  const updateMut = useMutation({
    mutationFn: meApi.update,
    onSuccess: (user) => {
      updateUser(user)
      qc.setQueryData(['me'], user)
      message.success('Đã cập nhật hồ sơ')
    },
    onError: showApiError,
  })

  const pwdMut = useMutation({
    mutationFn: meApi.changePassword,
    onSuccess: () => message.success('Đã đổi mật khẩu'),
    onError: showApiError,
  })

  return (
    <div>
      <PageHeader title="Hồ sơ cá nhân" />
      <Space direction="vertical" size={24} style={{ width: '100%', maxWidth: 560 }}>
        <Card title="Thông tin" loading={isLoading}>
          {data ? (
            <Form
              layout="vertical"
              initialValues={{ fullName: data.fullName, phone: data.phone, email: data.email }}
              onFinish={(v) => updateMut.mutate({ fullName: v.fullName, phone: v.phone })}
            >
              <Form.Item name="fullName" label="Họ tên" rules={[{ required: true }]}>
                <Input />
              </Form.Item>
              <Form.Item name="email" label="Email">
                <Input disabled />
              </Form.Item>
              <Form.Item name="phone" label="SĐT" rules={[{ required: true }, phoneRule]}>
                <Input />
              </Form.Item>
              <Typography.Text type="secondary">Vai trò: {data.role}</Typography.Text>
              <div style={{ marginTop: 16 }}>
                <Button type="primary" htmlType="submit" loading={updateMut.isPending}>
                  Lưu
                </Button>
              </div>
            </Form>
          ) : null}
        </Card>
        <Card title="Đổi mật khẩu">
          <Form layout="vertical" onFinish={(v) => pwdMut.mutate(v)}>
            <Form.Item name="currentPassword" label="Mật khẩu hiện tại" rules={[{ required: true }]}>
              <Input.Password />
            </Form.Item>
            <Form.Item name="newPassword" label="Mật khẩu mới" rules={[{ required: true }, passwordRule]}>
              <Input.Password />
            </Form.Item>
            <Button type="primary" htmlType="submit" loading={pwdMut.isPending}>
              Đổi mật khẩu
            </Button>
          </Form>
        </Card>
      </Space>
    </div>
  )
}
