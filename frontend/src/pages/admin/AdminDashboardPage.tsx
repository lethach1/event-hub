import { Table } from 'antd'
import { keepPreviousData, useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { adminApi } from '../../api/admin'
import { DateRangeFilter } from '../../components/DateRangeFilter'
import { EmptyState } from '../../components/EmptyState'
import { MoneyText } from '../../components/MoneyText'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import type { EventListItem } from '../../types/event'
import { dayRange, formatDateTime } from '../../utils/datetime'
import { formatNumber, formatPercent } from '../../utils/format'
import { useSearchFilters } from '../../utils/searchFilters'

export function AdminDashboardPage() {
  const filters = useSearchFilters()
  const from = filters.text('from')
  const to = filters.text('to')
  const range = dayRange(from, to)
  const query = useQuery({
    queryKey: ['admin-dashboard', range],
    queryFn: () => adminApi.dashboard(range),
    placeholderData: keepPreviousData,
  })

  return (
    <>
      <PageHeader title="Tổng quan" />
      <div className="filters">
        <label>
          Khoảng thời gian
          <DateRangeFilter from={from} to={to} onChange={filters.setFilter} />
        </label>
      </div>
      <PageState query={query}>
        {(d) => (
          <>
            <h2 className="section-title">Cần xử lý</h2>
            <div className="stat-grid">
              <Stat label="Lượt chờ thanh toán" value={formatNumber(d.pendingPayments)} />
              <Stat label="Yêu cầu chờ hoàn tiền" value={formatNumber(d.pendingRefunds)} />
            </div>
            <h2 className="section-title">Số liệu</h2>
            <div className="stat-grid">
              <Stat label="Sự kiện đang mở đăng ký" value={formatNumber(d.openEvents)} />
              <Stat
                label={from || to ? 'Sự kiện trong khoảng chọn' : 'Sự kiện trong tháng'}
                value={formatNumber(d.eventsInPeriod)}
              />
              <Stat label="Lượt đăng ký" value={formatNumber(d.totalRegistrations)} />
              <Stat label="Vé hợp lệ" value={formatNumber(d.validTickets)} />
              <Stat label="Tỷ lệ check-in" value={formatPercent(d.checkInRate)} />
              <Stat label="Tổng thu" value={<MoneyText value={d.receiptTotal} />} />
              <Stat label="Tổng chi" value={<MoneyText value={d.payoutRefundTotal} />} />
              <Stat label="Tiền phạt giữ lại" value={<MoneyText value={d.penaltyTotal} />} />
            </div>
            <h2 className="section-title">Sự kiện sắp diễn ra</h2>
            <Table<EventListItem>
              className="table-striped"
              size="middle"
              rowKey="id"
              dataSource={d.upcomingEvents}
              pagination={false}
              scroll={{ x: 600 }}
              locale={{ emptyText: <EmptyState description="Chưa có sự kiện nào sắp diễn ra" /> }}
              columns={[
                {
                  title: 'Sự kiện',
                  dataIndex: 'title',
                  render: (title: string, row) => <Link to={`/admin/events/${row.id}/registrations`}>{title}</Link>,
                },
                { title: 'Bắt đầu', dataIndex: 'startAt', render: (v?: string | null) => formatDateTime(v) },
                {
                  title: 'Chỗ đã dùng',
                  align: 'right',
                  render: (_, row) => `${row.seatsUsed} / ${row.capacity}`,
                },
              ]}
            />
          </>
        )}
      </PageState>
    </>
  )
}

function Stat({ label, value }: { label: string; value: ReactNode }) {
  return (
    <div className="stat">
      <span>{label}</span>
      <strong>{value}</strong>
    </div>
  )
}
