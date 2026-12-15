import { Button, Form, Input, Modal, Popconfirm, Space, Switch, Table, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { adminApi } from '../../api/admin'
import { PageHeader } from '../../components/PageHeader'
import { showApiError } from '../../utils/error'
import type { Category } from '../../types/event'

export function AdminCategoriesPage() {
  const qc = useQueryClient()
  const [open, setOpen] = useState(false)
  const [editing, setEditing] = useState<Category | null>(null)
  const [form] = Form.useForm()

  const { data, isLoading } = useQuery({
    queryKey: ['admin-categories'],
    queryFn: adminApi.categories.list,
  })

  const saveMut = useMutation({
    mutationFn: async (values: { name: string; description?: string; isVisible?: boolean }) => {
      if (editing) return adminApi.categories.update(editing.id, values)
      return adminApi.categories.create(values)
    },
    onSuccess: () => {
      message.success('Đã lưu danh mục')
      setOpen(false)
      setEditing(null)
      qc.invalidateQueries({ queryKey: ['admin-categories'] })
      qc.invalidateQueries({ queryKey: ['categories'] })
    },
    onError: showApiError,
  })

  const deleteMut = useMutation({
    mutationFn: adminApi.categories.remove,
    onSuccess: () => {
      message.success('Đã xóa')
      qc.invalidateQueries({ queryKey: ['admin-categories'] })
    },
    onError: showApiError,
  })

  return (
    <div>
      <PageHeader
        title="Danh mục"
        extra={
          <Button
            type="primary"
            onClick={() => {
              setEditing(null)
              form.resetFields()
              form.setFieldsValue({ isVisible: true })
              setOpen(true)
            }}
          >
            Thêm
          </Button>
        }
      />
      <Table<Category>
        rowKey="id"
        loading={isLoading}
        dataSource={data}
        columns={[
          { title: 'Tên', dataIndex: 'name' },
          { title: 'Mô tả', dataIndex: 'description' },
          {
            title: 'Hiện',
            dataIndex: 'isVisible',
            render: (v: boolean) => (v ? 'Có' : 'Ẩn'),
          },
          {
            title: '',
            render: (_, row) => (
              <Space>
                <Button
                  size="small"
                  onClick={() => {
                    setEditing(row)
                    form.setFieldsValue(row)
                    setOpen(true)
                  }}
                >
                  Sửa
                </Button>
                <Popconfirm title="Xóa danh mục?" onConfirm={() => deleteMut.mutate(row.id)}>
                  <Button size="small" danger>
                    Xóa
                  </Button>
                </Popconfirm>
              </Space>
            ),
          },
        ]}
      />
      <Modal
        title={editing ? 'Sửa danh mục' : 'Thêm danh mục'}
        open={open}
        onCancel={() => setOpen(false)}
        footer={null}
      >
        <Form form={form} layout="vertical" onFinish={(v) => saveMut.mutate(v)}>
          <Form.Item name="name" label="Tên" rules={[{ required: true, max: 100 }]}>
            <Input />
          </Form.Item>
          <Form.Item name="description" label="Mô tả">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Form.Item name="isVisible" label="Hiển thị" valuePropName="checked">
            <Switch />
          </Form.Item>
          <Button type="primary" htmlType="submit" loading={saveMut.isPending} block>
            Lưu
          </Button>
        </Form>
      </Modal>
    </div>
  )
}
