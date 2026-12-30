import { Button, Form, Input, Modal, Popconfirm, Space, Switch, Table, Tag, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { adminApi } from '../../api/admin'
import { EmptyState } from '../../components/EmptyState'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import type { Category } from '../../types/event'
import { showApiError, showFormError } from '../../utils/error'

interface CategoryValues {
  name: string
  description?: string
  isVisible: boolean
}

export function AdminCategoriesPage() {
  const [editing, setEditing] = useState<Category | 'new' | null>(null)
  const query = useQuery({ queryKey: ['admin-categories'], queryFn: adminApi.categories.list })

  return (
    <>
      <PageHeader
        title="Danh mục sự kiện"
        extra={
          <Button type="primary" onClick={() => setEditing('new')}>
            Thêm danh mục
          </Button>
        }
      />
      <PageState query={query}>
        {(categories) => (
          <Table<Category>
            className="table-striped"
            size="middle"
            rowKey="id"
            dataSource={categories}
            pagination={false}
            scroll={{ x: 600 }}
            locale={{ emptyText: <EmptyState description="Chưa có danh mục nào" /> }}
            columns={[
              { title: 'Tên', dataIndex: 'name' },
              { title: 'Mô tả', dataIndex: 'description', render: (v?: string | null) => v || '—' },
              {
                title: 'Hiển thị',
                dataIndex: 'isVisible',
                render: (v: boolean) => (v ? <Tag color="success">Đang hiện</Tag> : <Tag>Đang ẩn</Tag>),
              },
              { title: 'Thao tác', render: (_, row) => <RowActions category={row} onEdit={() => setEditing(row)} /> },
            ]}
          />
        )}
      </PageState>
      {editing ? (
        <CategoryModal category={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />
      ) : null}
    </>
  )
}

function useRefresh() {
  const queryClient = useQueryClient()
  return () => {
    queryClient.invalidateQueries({ queryKey: ['admin-categories'] })
    queryClient.invalidateQueries({ queryKey: ['categories'] })
  }
}

function RowActions({ category, onEdit }: { category: Category; onEdit: () => void }) {
  const refresh = useRefresh()
  const toggle = useMutation({
    mutationFn: () => adminApi.categories.update(category.id, { isVisible: !category.isVisible }),
    onSuccess: () => {
      message.success('Đã lưu')
      refresh()
    },
    onError: showApiError,
  })
  const remove = useMutation({
    mutationFn: () => adminApi.categories.remove(category.id),
    onSuccess: () => {
      message.success('Đã xóa')
      refresh()
    },
    onError: showApiError,
  })

  return (
    <Space>
      <Button size="small" onClick={onEdit}>
        Sửa
      </Button>
      <Button size="small" loading={toggle.isPending} onClick={() => toggle.mutate()}>
        {category.isVisible ? 'Ẩn' : 'Hiện'}
      </Button>
      <Popconfirm title="Xóa danh mục này?" okText="Xóa" cancelText="Không" onConfirm={() => remove.mutate()}>
        <Button size="small" danger loading={remove.isPending}>
          Xóa
        </Button>
      </Popconfirm>
    </Space>
  )
}

function CategoryModal({ category, onClose }: { category?: Category; onClose: () => void }) {
  const refresh = useRefresh()
  const [form] = Form.useForm<CategoryValues>()
  const save = useMutation({
    mutationFn: (values: CategoryValues) =>
      category ? adminApi.categories.update(category.id, values) : adminApi.categories.create(values),
    onSuccess: () => {
      message.success('Đã lưu')
      refresh()
      onClose()
    },
    onError: (e) => showFormError(form, e),
  })

  return (
    <Modal title={category ? 'Sửa danh mục' : 'Thêm danh mục'} open onCancel={onClose} footer={null}>
      <Form
        form={form}
        layout="vertical"
        requiredMark={false}
        initialValues={{
          name: category?.name,
          description: category?.description ?? '',
          isVisible: category?.isVisible ?? true,
        }}
        onFinish={(v) => save.mutate(v)}
      >
        <Form.Item
          name="name"
          label="Tên danh mục"
          rules={[
            { required: true, whitespace: true, message: 'Nhập tên danh mục' },
            { max: 100, message: 'Tên danh mục tối đa 100 ký tự' },
          ]}
        >
          <Input />
        </Form.Item>
        <Form.Item name="description" label="Mô tả" rules={[{ max: 255, message: 'Mô tả tối đa 255 ký tự' }]}>
          <Input.TextArea rows={2} />
        </Form.Item>
        <Form.Item
          name="isVisible"
          label="Cho chọn khi tạo sự kiện"
          layout="horizontal"
          colon={false}
          valuePropName="checked"
        >
          <Switch />
        </Form.Item>
        <Button type="primary" htmlType="submit" loading={save.isPending} block>
          Lưu
        </Button>
      </Form>
    </Modal>
  )
}
