import { Button, Select, Table, Tag } from 'antd'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { cashierApi } from '../../api/cashier'
import { ledgerApi } from '../../api/ledger'
import { EmptyState } from '../../components/EmptyState'
import { MoneyText } from '../../components/MoneyText'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import { SearchBox } from '../../components/SearchBox'
import { RegistrationStatusTag } from '../../components/StatusTag'
import type { CashierRegistration } from '../../types/cashier'
import { formatDateTime, formatRemaining, hoursUntil } from '../../utils/datetime'
import { registrationStatuses, registrationStatusLabels, toOptions } from '../../utils/labels'
import { usePageInRange, useSearchFilters } from '../../utils/searchFilters'

const PAGE_SIZE = 20
const URGENT_HOURS = 6

function isUrgent(row: CashierRegistration): boolean {
  const hours = row.status === 'PENDING_PAYMENT' ? hoursUntil(row.holdExpiresAt) : null
  return hours != null && hours < URGENT_HOURS
}

export function CashierLookupPage() {
  const filters = useSearchFilters()
  const q = filters.text('q')
  const eventId = filters.id('eventId')
  const allStatuses = filters.text('status') === 'ALL'
  const status = filters.choice('status', registrationStatuses) ?? 'PENDING_PAYMENT'
  const search = {
    q,
    eventId,
    status: allStatuses ? undefined : status,
    allStatuses: allStatuses || undefined,
    page: filters.page,
    size: PAGE_SIZE,
  }

  const { data: events } = useQuery({ queryKey: ['ledger-events'], queryFn: ledgerApi.events })
  const query = useQuery({
    queryKey: ['cashier-registrations', search],
    queryFn: () => cashierApi.registrations(search),
    placeholderData: keepPreviousData,
  })
  usePageInRange(filters, query.data)

  return (
    <>
      <PageHeader title="Tra cứu lượt đăng ký" />
      <div className="filters">
        <label>
          Tìm kiếm
          <SearchBox
            value={q}
            placeholder="Mã đăng ký, tên, email, số điện thoại"
            onSearch={(value) => filters.setFilter({ q: value })}
          />
        </label>
        <label>
          Sự kiện
          <Select
            allowClear
            showSearch={{ optionFilterProp: 'label' }}
            placeholder="Tất cả"
            style={{ width: 260 }}
            value={eventId}
            options={(events ?? []).map((e) => ({ value: e.id, label: e.title }))}
            onChange={(v) => filters.setFilter({ eventId: v })}
          />
        </label>
        <label>
          Trạng thái
          <Select
            style={{ width: 180 }}
            value={allStatuses ? 'ALL' : status}
            options={[{ value: 'ALL', label: 'Tất cả' }, ...toOptions(registrationStatusLabels)]}
            onChange={(v) => filters.setFilter({ status: v })}
          />
        </label>
      </div>
      <PageState query={query}>
        {(page) => (
          <Table<CashierRegistration>
            className="table-striped"
            size="middle"
            rowKey="code"
            loading={query.isPlaceholderData}
            dataSource={page.items}
            scroll={{ x: 1000 }}
            locale={{ emptyText: <EmptyState description="Không có lượt đăng ký nào khớp bộ lọc" /> }}
            rowClassName={(row) => (isUrgent(row) ? 'row-urgent' : '')}
            pagination={filters.pagination(page.totalElements, PAGE_SIZE)}
            columns={[
              { title: 'Mã đăng ký', dataIndex: 'code', render: (v: string) => <span className="mono">{v}</span> },
              {
                title: 'Người đăng ký',
                dataIndex: 'attendeeName',
                render: (name: string, row) => (
                  <>
                    {name}
                    <div className="muted">
                      {row.attendeePhone} · {row.attendeeEmail}
                    </div>
                  </>
                ),
              },
              { title: 'Sự kiện', dataIndex: 'eventTitle' },
              {
                title: 'Phải trả',
                dataIndex: 'amountDue',
                align: 'right',
                render: (v: number) => <MoneyText value={v} />,
              },
              {
                title: 'Trạng thái',
                dataIndex: 'status',
                render: (s: CashierRegistration['status']) => <RegistrationStatusTag status={s} />,
              },
              {
                title: 'Hạn giữ chỗ',
                dataIndex: 'holdExpiresAt',
                render: (v: string | null, row) =>
                  row.status === 'PENDING_PAYMENT' ? (
                    <>
                      {formatDateTime(v)}
                      <div>
                        {isUrgent(row) ? <Tag color="warning">Sắp hết hạn</Tag> : null}
                        Còn {formatRemaining(v)}
                      </div>
                    </>
                  ) : (
                    '—'
                  ),
              },
              {
                title: '',
                render: (_, row) => {
                  if (row.status === 'PENDING_PAYMENT') {
                    return (
                      <Link to={`/cashier/payments/${row.code}`}>
                        <Button size="small">Thu tiền</Button>
                      </Link>
                    )
                  }
                  if (row.status === 'REFUND_PENDING') {
                    return (
                      <Link to={`/cashier/refunds/${row.code}`}>
                        <Button size="small">Hoàn tiền</Button>
                      </Link>
                    )
                  }
                  return row.receiptCode ? <Link to={`/ledger/${row.receiptCode}`}>Xem phiếu thu</Link> : null
                },
              },
            ]}
          />
        )}
      </PageState>
    </>
  )
}
