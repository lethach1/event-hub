import { Select, Table } from 'antd'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { ledgerApi } from '../../api/ledger'
import { DateRangeFilter } from '../../components/DateRangeFilter'
import { EmptyState } from '../../components/EmptyState'
import { MoneyText } from '../../components/MoneyText'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import type { LedgerFilter, LedgerItem } from '../../types/cashier'
import { dayRange, formatDateTime } from '../../utils/datetime'
import { voucherTypeLabels } from '../../utils/labels'
import { usePageInRange, useSearchFilters } from '../../utils/searchFilters'

const PAGE_SIZE = 20

export function LedgerPage() {
  const filters = useSearchFilters()
  const type: LedgerFilter['type'] = filters.choice('type', ['PT', 'PC']) ?? 'ALL'
  const eventId = filters.id('eventId')
  const from = filters.text('from')
  const to = filters.text('to')
  const filter = { type, eventId, ...dayRange(from, to) }

  const { data: events } = useQuery({ queryKey: ['ledger-events'], queryFn: ledgerApi.events })
  const { data: summary } = useQuery({
    queryKey: ['ledger-summary', filter],
    queryFn: () => ledgerApi.summary(filter),
  })
  const query = useQuery({
    queryKey: ['ledger', filter, filters.page],
    queryFn: () => ledgerApi.list({ ...filter, page: filters.page, size: PAGE_SIZE }),
    placeholderData: keepPreviousData,
  })
  usePageInRange(filters, query.data)

  return (
    <>
      <PageHeader title="Sổ thu chi" />
      <div className="filters">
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
          Khoảng ngày
          <DateRangeFilter from={from} to={to} onChange={filters.setFilter} />
        </label>
        <label>
          Loại phiếu
          <Select
            style={{ width: 140 }}
            value={type}
            options={[
              { value: 'ALL', label: 'Tất cả' },
              { value: 'PT', label: voucherTypeLabels.PT },
              { value: 'PC', label: voucherTypeLabels.PC },
            ]}
            onChange={(v) => filters.setFilter({ type: v === 'ALL' ? undefined : v })}
          />
        </label>
      </div>
      <PageState query={query}>
        {(page) => (
          <Table<LedgerItem>
            className="table-striped"
            size="middle"
            rowKey="voucherCode"
            loading={query.isPlaceholderData}
            dataSource={page.items}
            scroll={{ x: 1000 }}
            locale={{ emptyText: <EmptyState description="Không có phiếu nào khớp bộ lọc" /> }}
            pagination={filters.pagination(page.totalElements, PAGE_SIZE)}
            columns={[
              {
                title: 'Mã phiếu',
                dataIndex: 'voucherCode',
                render: (code: string) => (
                  <Link className="mono" to={`/ledger/${code}`}>
                    {code}
                  </Link>
                ),
              },
              { title: 'Ngày', dataIndex: 'createdAt', render: (v: string) => formatDateTime(v) },
              {
                title: 'Loại',
                dataIndex: 'voucherType',
                render: (v: LedgerItem['voucherType']) => voucherTypeLabels[v],
              },
              { title: 'Người tham gia', dataIndex: 'attendeeName' },
              { title: 'Sự kiện', dataIndex: 'eventTitle' },
              {
                title: 'Số tiền',
                align: 'right',
                render: (_, row) => (
                  <>
                    <MoneyText value={row.voucherType === 'PC' ? row.refundAmount : row.amount} />
                    {row.penaltyAmount ? (
                      <div className="muted">
                        Phạt <MoneyText value={row.penaltyAmount} />
                      </div>
                    ) : null}
                  </>
                ),
              },
              { title: 'Người lập', dataIndex: 'createdByName', render: (v?: string | null) => v || '—' },
            ]}
          />
        )}
      </PageState>
      {summary ? (
        <section style={{ marginTop: 24 }} aria-label="Tổng theo bộ lọc">
          <h2 className="section-title">Tổng theo bộ lọc hiện tại</h2>
          <div className="stat-grid">
            <Total label="Tổng thu" value={summary.receiptTotal} />
            <Total label="Tổng thực hoàn" value={summary.refundTotal} />
            <Total label="Tổng tiền phạt" value={summary.penaltyTotal} />
            <Total label="Số dư còn lại" value={summary.balance} />
          </div>
        </section>
      ) : null}
    </>
  )
}

function Total({ label, value }: { label: string; value: number }) {
  return (
    <div className="stat">
      <span>{label}</span>
      <strong>
        <MoneyText value={value} />
      </strong>
    </div>
  )
}
