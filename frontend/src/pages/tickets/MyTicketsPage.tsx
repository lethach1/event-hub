import { Button, Table, Tabs } from 'antd'
import { useQuery } from '@tanstack/react-query'
import { Link, useNavigate } from 'react-router-dom'
import { registrationsApi } from '../../api/registrations'
import { EmptyState } from '../../components/EmptyState'
import { PriceText } from '../../components/MoneyText'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import { RegistrationStatusTag } from '../../components/StatusTag'
import type { RegistrationListItem } from '../../types/registration'
import { formatDateTime } from '../../utils/datetime'
import { usePageInRange, useSearchFilters } from '../../utils/searchFilters'

const PAGE_SIZE = 20

export function MyTicketsPage() {
  const filters = useSearchFilters()
  const navigate = useNavigate()
  const history = filters.text('tab') === 'history'
  const search = { group: history ? ('HISTORY' as const) : ('ACTIVE' as const), page: filters.page, size: PAGE_SIZE }
  const query = useQuery({
    queryKey: ['my-registrations', search],
    queryFn: () => registrationsApi.myList(search),
  })
  usePageInRange(filters, query.data)

  return (
    <>
      <PageHeader title="Vé của tôi" />
      <Tabs
        activeKey={history ? 'history' : 'active'}
        onChange={(key) => filters.setFilter({ tab: key === 'history' ? 'history' : undefined })}
        items={[
          { key: 'active', label: 'Đang hiệu lực' },
          { key: 'history', label: 'Lịch sử' },
        ]}
      />
      <PageState query={query}>
        {(page) =>
          page.items.length === 0 ? (
            history ? (
              <EmptyState description="Chưa có vé nào trong lịch sử" />
            ) : (
              <EmptyState
                description="Bạn chưa có vé nào đang hiệu lực"
                actionLabel="Xem sự kiện"
                onAction={() => navigate('/events')}
              />
            )
          ) : (
            <Table<RegistrationListItem>
              className="table-striped"
              rowKey="code"
              dataSource={page.items}
              scroll={{ x: 720 }}
              pagination={filters.pagination(page.totalElements, PAGE_SIZE)}
              columns={[
                {
                  title: 'Sự kiện',
                  dataIndex: 'eventTitle',
                  render: (title: string, row) => (
                    <>
                      <Link to={`/my-tickets/${row.code}`}>{title}</Link>
                      <div className="mono muted">{row.code}</div>
                    </>
                  ),
                },
                { title: 'Bắt đầu', dataIndex: 'eventStartAt', render: (v: string) => formatDateTime(v) },
                {
                  title: 'Trạng thái',
                  dataIndex: 'status',
                  render: (status: RegistrationListItem['status']) => <RegistrationStatusTag status={status} />,
                },
                {
                  title: 'Phải trả',
                  dataIndex: 'amountDue',
                  align: 'right',
                  render: (v: number) => <PriceText value={v} />,
                },
                {
                  title: 'Hành động',
                  render: (_, row) => (
                    <Link to={row.canFeedback ? `/my-tickets/${row.code}/feedback` : `/my-tickets/${row.code}`}>
                      <Button size="small">{actionLabel(row)}</Button>
                    </Link>
                  ),
                },
              ]}
            />
          )
        }
      </PageState>
    </>
  )
}

function actionLabel(row: RegistrationListItem): string {
  if (row.canFeedback) return 'Đánh giá'
  switch (row.status) {
    case 'PENDING_PAYMENT':
      return 'Thanh toán'
    case 'CONFIRMED':
      return 'Xem mã QR'
    case 'WAITLISTED':
      return 'Xem thứ tự'
    default:
      return 'Xem chi tiết'
  }
}
