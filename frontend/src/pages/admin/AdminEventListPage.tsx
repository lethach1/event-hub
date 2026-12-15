import { Button, Popconfirm, Space, Table, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router-dom'
import { adminApi } from '../../api/admin'
import { PageHeader } from '../../components/PageHeader'
import { EventStatusTag } from '../../components/StatusTag'
import { MoneyText } from '../../components/MoneyText'
import { formatDateTime } from '../../utils/datetime'
import { showApiError } from '../../utils/error'
import type { EventStatus } from '../../types/enums'
import type { EventListItem } from '../../types/event'

export function AdminEventListPage() {
  const [params, setParams] = useSearchParams()
  const page = Number(params.get('page') || '0')
  const qc = useQueryClient()

  const { data, isLoading } = useQuery({
    queryKey: ['admin-events', page],
    queryFn: () => adminApi.events.list({ page, size: 20 }),
  })

  const invalidate = () => qc.invalidateQueries({ queryKey: ['admin-events'] })

  const publishMut = useMutation({ mutationFn: adminApi.events.publish, onSuccess: () => { message.success('Đã publish'); invalidate() }, onError: showApiError })
  const hideMut = useMutation({ mutationFn: adminApi.events.hide, onSuccess: () => { message.success('Đã ẩn'); invalidate() }, onError: showApiError })
  const cloneMut = useMutation({ mutationFn: adminApi.events.clone, onSuccess: () => { message.success('Đã clone'); invalidate() }, onError: showApiError })
  const deleteMut = useMutation({ mutationFn: adminApi.events.remove, onSuccess: () => { message.success('Đã xóa'); invalidate() }, onError: showApiError })

  return (
    <div>
      <PageHeader
        title="Quản lý sự kiện"
        extra={
          <Link to="/quan-tri/su-kien/new">
            <Button type="primary">Tạo sự kiện</Button>
          </Link>
        }
      />
      <Table<EventListItem>
        rowKey="id"
        loading={isLoading}
        dataSource={data?.items}
        pagination={{
          current: page + 1,
          pageSize: 20,
          total: data?.totalElements,
          onChange: (p) => setParams({ page: String(p - 1) }),
        }}
        columns={[
          {
            title: 'Tiêu đề',
            dataIndex: 'title',
            render: (t, row) => <Link to={`/quan-tri/su-kien/${row.id}`}>{t}</Link>,
          },
          { title: 'Bắt đầu', dataIndex: 'startAt', render: (v) => formatDateTime(v) },
          { title: 'Giá', dataIndex: 'ticketPrice', render: (v) => <MoneyText value={v} /> },
          { title: 'Chỗ', render: (_, r) => `${r.seatsUsed}/${r.capacity}` },
          {
            title: 'TT',
            dataIndex: 'status',
            render: (s: EventStatus) => <EventStatusTag status={s} />,
          },
          {
            title: 'Thao tác',
            render: (_, row) => (
              <Space wrap>
                <Link to={`/quan-tri/su-kien/${row.id}/dang-ky`}>
                  <Button size="small">Đăng ký</Button>
                </Link>
                {row.status === 'DRAFT' || row.status === 'HIDDEN' ? (
                  <Button size="small" onClick={() => publishMut.mutate(row.id)}>
                    Publish
                  </Button>
                ) : null}
                {row.status === 'PUBLISHED' ? (
                  <Button size="small" onClick={() => hideMut.mutate(row.id)}>
                    Ẩn
                  </Button>
                ) : null}
                <Button size="small" onClick={() => cloneMut.mutate(row.id)}>
                  Clone
                </Button>
                {row.status === 'DRAFT' ? (
                  <Popconfirm title="Xóa nháp?" onConfirm={() => deleteMut.mutate(row.id)}>
                    <Button size="small" danger>
                      Xóa
                    </Button>
                  </Popconfirm>
                ) : null}
              </Space>
            ),
          },
        ]}
      />
    </div>
  )
}
