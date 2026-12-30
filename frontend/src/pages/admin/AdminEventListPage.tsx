import { Button, Popconfirm, Select, Space, Table, message } from 'antd'
import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { adminApi } from '../../api/admin'
import { CancelEventModal } from '../../components/CancelEventModal'
import { EmptyState } from '../../components/EmptyState'
import { PriceText } from '../../components/MoneyText'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import { SearchBox } from '../../components/SearchBox'
import { EventStatusTag } from '../../components/StatusTag'
import type { EventStatus } from '../../types/enums'
import type { EventListItem } from '../../types/event'
import { formatDateTime } from '../../utils/datetime'
import { showApiError } from '../../utils/error'
import { eventStatusLabels, toOptions } from '../../utils/labels'
import { usePageInRange, useSearchFilters } from '../../utils/searchFilters'

const PAGE_SIZE = 20
const eventStatuses = Object.keys(eventStatusLabels) as EventStatus[]

export function AdminEventListPage() {
  const filters = useSearchFilters()
  const q = filters.text('q')
  const status = filters.choice('status', eventStatuses)
  const search = { q, status, page: filters.page, size: PAGE_SIZE }
  const [cancelling, setCancelling] = useState<EventListItem | null>(null)
  const query = useQuery({
    queryKey: ['admin-events', search],
    queryFn: () => adminApi.events.list(search),
    placeholderData: keepPreviousData,
  })
  usePageInRange(filters, query.data)

  return (
    <>
      <PageHeader
        title="Quản lý sự kiện"
        extra={
          <Link to="/admin/events/new">
            <Button type="primary">Tạo sự kiện</Button>
          </Link>
        }
      />
      <div className="filters">
        <label>
          Tìm kiếm
          <SearchBox value={q} placeholder="Tên sự kiện" onSearch={(value) => filters.setFilter({ q: value })} />
        </label>
        <label>
          Trạng thái
          <Select
            allowClear
            placeholder="Tất cả"
            style={{ width: 170 }}
            value={status}
            options={toOptions(eventStatusLabels)}
            onChange={(v) => filters.setFilter({ status: v })}
          />
        </label>
      </div>
      <PageState query={query}>
        {(page) => (
          <Table<EventListItem>
            className="table-striped"
            size="middle"
            rowKey="id"
            loading={query.isPlaceholderData}
            dataSource={page.items}
            scroll={{ x: 1000 }}
            locale={{ emptyText: <EmptyState description="Không có sự kiện nào khớp bộ lọc" /> }}
            pagination={filters.pagination(page.totalElements, PAGE_SIZE)}
            columns={[
              {
                title: 'Sự kiện',
                dataIndex: 'title',
                minWidth: 200,
                onCell: () => ({ style: { overflowWrap: 'anywhere' } }),
                render: (title: string, row) => (
                  <>
                    <Link to={`/admin/events/${row.id}`}>{title}</Link>
                    <div className="muted">{row.categoryName}</div>
                  </>
                ),
              },
              { title: 'Bắt đầu', dataIndex: 'startAt', render: (v?: string | null) => formatDateTime(v) },
              {
                title: 'Giá vé',
                dataIndex: 'ticketPrice',
                align: 'right',
                render: (v: number) => <PriceText value={v} />,
              },
              { title: 'Chỗ đã dùng', align: 'right', render: (_, row) => `${row.seatsUsed} / ${row.capacity}` },
              { title: 'Trạng thái', dataIndex: 'status', render: (s: EventStatus) => <EventStatusTag status={s} /> },
              { title: 'Thao tác', render: (_, row) => <RowActions event={row} onCancel={() => setCancelling(row)} /> },
            ]}
          />
        )}
      </PageState>
      {cancelling ? <CancelEventModal event={cancelling} onClose={() => setCancelling(null)} /> : null}
    </>
  )
}

function RowActions({ event, onCancel }: { event: EventListItem; onCancel: () => void }) {
  const queryClient = useQueryClient()
  const navigate = useNavigate()
  const done = (text: string) => {
    message.success(text)
    queryClient.invalidateQueries({ queryKey: ['admin-events'] })
    queryClient.invalidateQueries({ queryKey: ['admin-event', event.id] })
  }
  const publish = useMutation({
    mutationFn: () => adminApi.events.publish(event.id),
    onSuccess: () => done('Đã đăng sự kiện'),
    onError: showApiError,
  })
  const hide = useMutation({
    mutationFn: () => adminApi.events.hide(event.id),
    onSuccess: () => done('Đã ẩn sự kiện'),
    onError: showApiError,
  })
  const remove = useMutation({
    mutationFn: () => adminApi.events.remove(event.id),
    onSuccess: () => done('Đã xóa'),
    onError: showApiError,
  })
  const clone = useMutation({
    mutationFn: () => adminApi.events.clone(event.id),
    onSuccess: (copy) => {
      done('Đã nhân bản, mời nhập thời gian cho sự kiện mới')
      navigate(`/admin/events/${copy.id}`)
    },
    onError: showApiError,
  })

  const { status } = event
  return (
    <Space wrap size={[8, 4]}>
      <Link to={`/admin/events/${event.id}/registrations`}>
        <Button size="small">Người đăng ký</Button>
      </Link>
      {status === 'DRAFT' || status === 'HIDDEN' ? (
        <Button size="small" loading={publish.isPending} onClick={() => publish.mutate()}>
          {status === 'HIDDEN' ? 'Hiện lại' : 'Đăng'}
        </Button>
      ) : null}
      {status === 'PUBLISHED' ? (
        <Popconfirm
          title="Ẩn sự kiện?"
          description="Sự kiện không nhận đăng ký mới. Vé đã cấp vẫn có giá trị."
          okText="Ẩn"
          cancelText="Không"
          onConfirm={() => hide.mutate()}
        >
          <Button size="small" loading={hide.isPending}>
            Ẩn
          </Button>
        </Popconfirm>
      ) : null}
      <Button size="small" loading={clone.isPending} onClick={() => clone.mutate()}>
        Nhân bản
      </Button>
      {status === 'DRAFT' ? (
        <Popconfirm title="Xóa bản nháp này?" okText="Xóa" cancelText="Không" onConfirm={() => remove.mutate()}>
          <Button size="small" danger loading={remove.isPending}>
            Xóa
          </Button>
        </Popconfirm>
      ) : null}
      {status === 'DRAFT' || status === 'PUBLISHED' || status === 'HIDDEN' ? (
        <Button size="small" danger onClick={onCancel}>
          Hủy
        </Button>
      ) : null}
    </Space>
  )
}
