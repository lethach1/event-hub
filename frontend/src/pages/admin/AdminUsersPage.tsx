import { Button, Form, Input, Modal, Popconfirm, Radio, Select, Space, Table, Tag, message } from 'antd'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { adminApi } from '../../api/admin'
import { useAuth } from '../../auth/AuthContext'
import { EmptyState } from '../../components/EmptyState'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import { SearchBox } from '../../components/SearchBox'
import type { UserRole } from '../../types/enums'
import type { AdminUserCreatePayload, UserProfile } from '../../types/user'
import { formatDate, isBlocked } from '../../utils/datetime'
import { showApiError, showFormError } from '../../utils/error'
import { roleLabels, toOptions } from '../../utils/labels'
import { usePageInRange, useSearchFilters } from '../../utils/searchFilters'
import { emailRules, nameRules, passwordRules, phoneRules } from '../../utils/validation'

const PAGE_SIZE = 20
const roles = Object.keys(roleLabels) as UserRole[]

export function AdminUsersPage() {
  const filters = useSearchFilters()
  const q = filters.text('q')
  const role = filters.choice('role', roles)
  const state = filters.choice('state', ['active', 'locked'])
  const search = {
    q,
    role,
    isActive: state ? state === 'active' : undefined,
    page: filters.page,
    size: PAGE_SIZE,
  }
  const [creating, setCreating] = useState(false)
  const query = useQuery({
    queryKey: ['admin-users', search],
    queryFn: () => adminApi.users.list(search),
    placeholderData: keepPreviousData,
  })
  usePageInRange(filters, query.data)

  return (
    <>
      <PageHeader
        title="Người dùng"
        extra={
          <Button type="primary" onClick={() => setCreating(true)}>
            Tạo tài khoản nội bộ
          </Button>
        }
      />
      <div className="filters">
        <label>
          Tìm kiếm
          <SearchBox
            value={q}
            placeholder="Tên, email, số điện thoại"
            onSearch={(value) => filters.setFilter({ q: value })}
          />
        </label>
        <label>
          Vai trò
          <Select
            allowClear
            placeholder="Tất cả"
            style={{ width: 190 }}
            value={role}
            options={toOptions(roleLabels)}
            onChange={(v) => filters.setFilter({ role: v })}
          />
        </label>
        <label>
          Trạng thái
          <Select
            allowClear
            placeholder="Tất cả"
            style={{ width: 160 }}
            value={state}
            options={[
              { value: 'active', label: 'Đang hoạt động' },
              { value: 'locked', label: 'Đã khóa' },
            ]}
            onChange={(v) => filters.setFilter({ state: v })}
          />
        </label>
      </div>
      <PageState query={query}>
        {(page) => (
          <Table<UserProfile>
            className="table-striped"
            size="middle"
            rowKey="id"
            loading={query.isPlaceholderData}
            dataSource={page.items}
            scroll={{ x: 1000 }}
            locale={{ emptyText: <EmptyState description="Không có người dùng nào khớp bộ lọc" /> }}
            pagination={filters.pagination(page.totalElements, PAGE_SIZE)}
            columns={[
              { title: 'Họ tên', dataIndex: 'fullName' },
              { title: 'Email', dataIndex: 'email' },
              { title: 'Số điện thoại', dataIndex: 'phone' },
              { title: 'Vai trò', dataIndex: 'role', render: (r: UserRole) => roleLabels[r] },
              { title: 'Điểm uy tín', dataIndex: 'reputationPoint', align: 'right' },
              {
                title: 'Trạng thái',
                dataIndex: 'isActive',
                render: (v: boolean, row) => (
                  <>
                    {v ? <Tag color="success">Đang hoạt động</Tag> : <Tag color="error">Đã khóa</Tag>}
                    {isBlocked(row.blockedUntil) ? (
                      <div className="muted">Khóa đăng ký đến {formatDate(row.blockedUntil)}</div>
                    ) : null}
                  </>
                ),
              },
              { title: 'Thao tác', render: (_, row) => <RowActions row={row} /> },
            ]}
          />
        )}
      </PageState>
      {creating ? <CreateUserModal onClose={() => setCreating(false)} /> : null}
    </>
  )
}

function RowActions({ row }: { row: UserProfile }) {
  const { user } = useAuth()
  const queryClient = useQueryClient()
  const done = (text: string) => {
    message.success(text)
    queryClient.invalidateQueries({ queryKey: ['admin-users'] })
  }
  const setActive = useMutation({
    mutationFn: () => adminApi.users.setActive(row.id, !row.isActive),
    onSuccess: () => done(row.isActive ? 'Đã khóa tài khoản' : 'Đã mở khóa tài khoản'),
    onError: showApiError,
  })
  const unblock = useMutation({
    mutationFn: () => adminApi.users.unblock(row.id),
    onSuccess: () => done('Đã gỡ khóa đăng ký'),
    onError: showApiError,
  })

  return (
    <Space>
      {row.id === user?.id ? null : row.isActive ? (
        <Popconfirm
          title={`Khóa tài khoản ${row.fullName}?`}
          description="Người này bị đăng xuất và không đăng nhập được. Vé đã có vẫn giữ nguyên."
          okText="Khóa"
          cancelText="Không"
          onConfirm={() => setActive.mutate()}
        >
          <Button size="small" danger loading={setActive.isPending}>
            Khóa
          </Button>
        </Popconfirm>
      ) : (
        <Button size="small" loading={setActive.isPending} onClick={() => setActive.mutate()}>
          Mở khóa
        </Button>
      )}
      {isBlocked(row.blockedUntil) ? (
        <Button size="small" loading={unblock.isPending} onClick={() => unblock.mutate()}>
          Gỡ khóa đăng ký
        </Button>
      ) : null}
    </Space>
  )
}

function CreateUserModal({ onClose }: { onClose: () => void }) {
  const queryClient = useQueryClient()
  const [form] = Form.useForm<AdminUserCreatePayload>()
  const create = useMutation({
    mutationFn: adminApi.users.create,
    onSuccess: () => {
      message.success('Đã tạo tài khoản')
      queryClient.invalidateQueries({ queryKey: ['admin-users'] })
      onClose()
    },
    onError: (e) => showFormError(form, e),
  })

  return (
    <Modal title="Tạo tài khoản nội bộ" open onCancel={onClose} footer={null}>
      <Form
        form={form}
        layout="vertical"
        requiredMark={false}
        initialValues={{ role: 'CASHIER' }}
        onFinish={(v) => create.mutate(v)}
      >
        <Form.Item name="role" label="Vai trò" extra="Vai trò không đổi được sau khi tạo.">
          <Radio.Group
            options={[
              { value: 'CASHIER', label: roleLabels.CASHIER },
              { value: 'CHECKIN', label: roleLabels.CHECKIN },
            ]}
          />
        </Form.Item>
        <Form.Item name="fullName" label="Họ tên" rules={nameRules}>
          <Input autoComplete="off" />
        </Form.Item>
        <Form.Item name="email" label="Email" rules={emailRules}>
          <Input type="email" autoComplete="off" />
        </Form.Item>
        <Form.Item name="phone" label="Số điện thoại" rules={phoneRules}>
          <Input inputMode="tel" autoComplete="off" />
        </Form.Item>
        <Form.Item name="password" label="Mật khẩu ban đầu" rules={passwordRules} extra="Từ 8 ký tự, có cả chữ và số">
          <Input.Password autoComplete="new-password" />
        </Form.Item>
        <Button type="primary" htmlType="submit" loading={create.isPending} block>
          Tạo tài khoản
        </Button>
      </Form>
    </Modal>
  )
}
