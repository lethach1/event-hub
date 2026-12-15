import { Button, Form, Input, Modal, Select, Space, Table, Tag, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { adminApi } from '../../api/admin'
import { PageHeader } from '../../components/PageHeader'
import { passwordRule, phoneRule } from '../../utils/validation'
import { showApiError } from '../../utils/error'
import type { UserRole } from '../../types/enums'
import type { UserProfile } from '../../types/user'
import { formatDate } from '../../utils/datetime'

export function AdminUsersPage() {
  const [params, setParams] = useSearchParams()
  const page = Number(params.get('page') || '0')
  const role = (params.get('role') as UserRole | null) || undefined
  const [open, setOpen] = useState(false)
  const [form] = Form.useForm()
  const qc = useQueryClient()

  const { data, isLoading } = useQuery({
    queryKey: ['admin-users', role, page],
    queryFn: () => adminApi.users.list({ role, page, size: 20 }),
  })

  const createMut = useMutation({
    mutationFn: adminApi.users.create,
    onSuccess: () => {
      message.success('Đã tạo người dùng')
      setOpen(false)
      qc.invalidateQueries({ queryKey: ['admin-users'] })
    },
    onError: showApiError,
  })

  const activeMut = useMutation({
    mutationFn: ({ id, isActive }: { id: number; isActive: boolean }) =>
      adminApi.users.setActive(id, isActive),
    onSuccess: () => {
      message.success('Đã cập nhật trạng thái')
      qc.invalidateQueries({ queryKey: ['admin-users'] })
    },
    onError: showApiError,
  })

  const unblockMut = useMutation({
    mutationFn: adminApi.users.unblock,
    onSuccess: () => {
      message.success('Đã gỡ khóa đăng ký')
      qc.invalidateQueries({ queryKey: ['admin-users'] })
    },
    onError: showApiError,
  })

  return (
    <div>
      <PageHeader
        title="Người dùng"
        extra={
          <Button type="primary" onClick={() => { form.resetFields(); form.setFieldsValue({ role: 'CASHIER' }); setOpen(true) }}>
            Tạo CASHIER/CHECKIN
          </Button>
        }
      />
      <Select
        allowClear
        placeholder="Lọc role"
        style={{ width: 180, marginBottom: 16 }}
        value={role}
        options={[
          { value: 'ATTENDEE', label: 'ATTENDEE' },
          { value: 'CASHIER', label: 'CASHIER' },
          { value: 'CHECKIN', label: 'CHECKIN' },
          { value: 'ADMIN', label: 'ADMIN' },
        ]}
        onChange={(v) => setParams({ role: v || '', page: '0' })}
      />
      <Table<UserProfile>
        rowKey="id"
        loading={isLoading}
        dataSource={data?.items}
        pagination={{
          current: page + 1,
          pageSize: 20,
          total: data?.totalElements,
          onChange: (p) => setParams({ role: role || '', page: String(p - 1) }),
        }}
        columns={[
          { title: 'Họ tên', dataIndex: 'fullName' },
          { title: 'Email', dataIndex: 'email' },
          { title: 'SĐT', dataIndex: 'phone' },
          { title: 'Role', dataIndex: 'role' },
          {
            title: 'Active',
            dataIndex: 'isActive',
            render: (v: boolean) => (v ? <Tag color="green">Yes</Tag> : <Tag>No</Tag>),
          },
          {
            title: 'Blocked until',
            dataIndex: 'blockedUntil',
            render: (v: string | null) => (v ? formatDate(v) : '—'),
          },
          {
            title: '',
            render: (_, row) => (
              <Space wrap>
                <Button
                  size="small"
                  onClick={() => activeMut.mutate({ id: row.id, isActive: !row.isActive })}
                >
                  {row.isActive ? 'Khóa' : 'Mở'}
                </Button>
                {row.blockedUntil ? (
                  <Button size="small" onClick={() => unblockMut.mutate(row.id)}>
                    Gỡ block ĐK
                  </Button>
                ) : null}
              </Space>
            ),
          },
        ]}
      />
      <Modal title="Tạo người dùng nội bộ" open={open} onCancel={() => setOpen(false)} footer={null}>
        <Form form={form} layout="vertical" onFinish={(v) => createMut.mutate(v)}>
          <Form.Item name="fullName" label="Họ tên" rules={[{ required: true }]}>
            <Input />
          </Form.Item>
          <Form.Item name="email" label="Email" rules={[{ required: true, type: 'email' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="phone" label="SĐT" rules={[{ required: true }, phoneRule]}>
            <Input />
          </Form.Item>
          <Form.Item name="password" label="Mật khẩu" rules={[{ required: true }, passwordRule]}>
            <Input.Password />
          </Form.Item>
          <Form.Item name="role" label="Role" rules={[{ required: true }]}>
            <Select
              options={[
                { value: 'CASHIER', label: 'CASHIER' },
                { value: 'CHECKIN', label: 'CHECKIN' },
              ]}
            />
          </Form.Item>
          <Button type="primary" htmlType="submit" loading={createMut.isPending} block>
            Tạo
          </Button>
        </Form>
      </Modal>
    </div>
  )
}
