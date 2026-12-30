import { Alert, Button, Select, Table, Tabs, message } from 'antd'
import { keepPreviousData, useMutation, useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { adminApi } from '../../api/admin'
import { EmptyState } from '../../components/EmptyState'
import { MoneyText, PriceText } from '../../components/MoneyText'
import { NotFoundPage } from '../../components/NotFoundPage'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import { ReviewList } from '../../components/ReviewList'
import { SearchBox } from '../../components/SearchBox'
import { EventStatusTag, RegistrationStatusTag } from '../../components/StatusTag'
import type { EventRegistrationRow } from '../../types/admin'
import type { EventDetail } from '../../types/event'
import { formatDateTime } from '../../utils/datetime'
import { downloadBlob } from '../../utils/download'
import { showApiError } from '../../utils/error'
import { formatPercent } from '../../utils/format'
import { registrationStatuses, registrationStatusLabels, toOptions } from '../../utils/labels'
import { usePageInRange, useSearchFilters } from '../../utils/searchFilters'

const PAGE_SIZE = 20
const NOT_FOUND = 'Không tìm thấy sự kiện này.'

export function AdminEventRegistrationsPage() {
  const eventId = Number(useParams().id)
  const valid = Number.isInteger(eventId) && eventId > 0
  const query = useQuery({
    queryKey: ['admin-event', eventId],
    queryFn: () => adminApi.events.detail(eventId),
    enabled: valid,
  })
  if (!valid) return <NotFoundPage message={NOT_FOUND} />
  return (
    <PageState query={query} notFound={NOT_FOUND}>
      {(event) => <EventTabs event={event} />}
    </PageState>
  )
}

function EventTabs({ event }: { event: EventDetail }) {
  const filters = useSearchFilters()
  const navigate = useNavigate()
  const completed = event.status === 'COMPLETED'
  const tab = completed && filters.text('tab') === 'report' ? 'report' : 'registrations'

  return (
    <>
      <p style={{ marginTop: 0 }}>
        <Link to="/admin/events">Quản lý sự kiện</Link> <span className="muted">/ {event.title}</span>
      </p>
      <PageHeader title={event.title} extra={<EventStatusTag status={event.status} />} />
      <Tabs
        activeKey={tab}
        onChange={(key) => {
          if (key === 'info') navigate(`/admin/events/${event.id}`)
          else filters.setFilter({ tab: key === 'report' ? 'report' : undefined })
        }}
        items={[
          { key: 'info', label: 'Thông tin' },
          { key: 'registrations', label: 'Người đăng ký' },
          { key: 'report', label: completed ? 'Báo cáo' : 'Báo cáo (mở khi kết thúc)', disabled: !completed },
        ]}
      />
      {tab === 'report' ? <Report eventId={event.id} /> : <Registrations eventId={event.id} />}
    </>
  )
}

function useDownload(fetcher: () => Promise<Blob>, filename: string) {
  return useMutation({
    mutationFn: fetcher,
    onSuccess: (blob) => {
      downloadBlob(blob, filename)
      message.success('Đã tải file Excel')
    },
    onError: showApiError,
  })
}

function Registrations({ eventId }: { eventId: number }) {
  const filters = useSearchFilters()
  const q = filters.text('q')
  const status = filters.choice('status', registrationStatuses)
  const search = { status, q, page: filters.page, size: PAGE_SIZE }

  const { data: counts } = useQuery({
    queryKey: ['admin-registration-counts', eventId],
    queryFn: () => adminApi.events.registrationCounts(eventId),
  })
  const query = useQuery({
    queryKey: ['admin-registrations', eventId, search],
    queryFn: () => adminApi.events.registrations(eventId, search),
    placeholderData: keepPreviousData,
  })
  usePageInRange(filters, query.data)
  const exportFile = useDownload(
    () => adminApi.events.exportRegistrations(eventId, { status, q }),
    `nguoi-dang-ky-su-kien-${eventId}.xlsx`,
  )

  return (
    <>
      <div className="stat-grid" style={{ gridTemplateColumns: 'repeat(auto-fit, minmax(120px, 1fr))' }}>
        {registrationStatuses.map((s) => (
          <button
            key={s}
            type="button"
            className="stat"
            aria-pressed={status === s}
            onClick={() => filters.setFilter({ status: status === s ? undefined : s })}
          >
            <span>{registrationStatusLabels[s]}</span>
            <strong>{counts?.[s] ?? 0}</strong>
          </button>
        ))}
      </div>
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
          Trạng thái
          <Select
            allowClear
            placeholder="Tất cả"
            style={{ width: 180 }}
            value={status}
            options={toOptions(registrationStatusLabels)}
            onChange={(v) => filters.setFilter({ status: v })}
          />
        </label>
        <Button loading={exportFile.isPending} onClick={() => exportFile.mutate()}>
          Xuất Excel
        </Button>
      </div>
      <PageState query={query}>
        {(page) => (
          <Table<EventRegistrationRow>
            className="table-striped"
            size="middle"
            rowKey="code"
            loading={query.isPlaceholderData}
            dataSource={page.items}
            scroll={{ x: 1200 }}
            locale={{ emptyText: <EmptyState description="Không có lượt đăng ký nào khớp bộ lọc" /> }}
            pagination={filters.pagination(page.totalElements, PAGE_SIZE)}
            columns={[
              { title: 'Mã đăng ký', dataIndex: 'code', render: (v: string) => <span className="mono">{v}</span> },
              { title: 'Họ tên', dataIndex: 'attendeeName' },
              { title: 'Email', dataIndex: 'attendeeEmail' },
              { title: 'Số điện thoại', dataIndex: 'attendeePhone' },
              {
                title: 'Trạng thái',
                dataIndex: 'status',
                render: (s: EventRegistrationRow['status']) => <RegistrationStatusTag status={s} />,
              },
              {
                title: 'Phải trả',
                dataIndex: 'amountDue',
                align: 'right',
                render: (v: number) => <PriceText value={v} />,
              },
              {
                title: 'Mã phiếu thu',
                dataIndex: 'receiptCode',
                render: (v?: string | null) =>
                  v ? (
                    <Link className="mono" to={`/ledger/${v}`}>
                      {v}
                    </Link>
                  ) : (
                    '—'
                  ),
              },
              { title: 'Đăng ký lúc', dataIndex: 'registeredAt', render: (v: string) => formatDateTime(v) },
              { title: 'Check-in lúc', dataIndex: 'checkedInAt', render: (v?: string | null) => formatDateTime(v) },
            ]}
          />
        )}
      </PageState>
    </>
  )
}

function Report({ eventId }: { eventId: number }) {
  const query = useQuery({
    queryKey: ['admin-event-report', eventId],
    queryFn: () => adminApi.events.report(eventId),
  })
  const exportFile = useDownload(() => adminApi.events.exportReport(eventId), `bao-cao-su-kien-${eventId}.xlsx`)

  return (
    <PageState query={query}>
      {(r) => (
        <>
          <div className="filters">
            <Button loading={exportFile.isPending} onClick={() => exportFile.mutate()}>
              Xuất báo cáo Excel
            </Button>
          </div>
          {r.statusCounts.REFUND_PENDING ? (
            <Alert
              type="warning"
              showIcon
              style={{ marginBottom: 16 }}
              title={`Còn ${r.statusCounts.REFUND_PENDING} yêu cầu chưa hoàn tiền, số liệu thu chi có thể thay đổi`}
            />
          ) : null}
          <h2 className="section-title">Lượt đăng ký</h2>
          <div className="stat-grid">
            <Stat label="Tổng lượt đăng ký" value={r.totalRegistrations} />
            <Stat label="Số người đến" value={r.checkedIn} />
            <Stat label="Số người vắng" value={r.noShow} />
            <Stat label="Số người hủy" value={r.cancelled} />
            <Stat label="Tỷ lệ check-in" value={formatPercent(r.checkInRate)} />
          </div>
          <h2 className="section-title">Theo trạng thái</h2>
          <div className="stat-grid">
            {registrationStatuses.map((s) => (
              <Stat key={s} label={registrationStatusLabels[s]} value={r.statusCounts[s] ?? 0} />
            ))}
          </div>
          <h2 className="section-title">Thu chi</h2>
          <div className="stat-grid">
            <Stat label="Tổng thu" value={<MoneyText value={r.receiptTotal} />} />
            <Stat label="Tổng hoàn" value={<MoneyText value={r.refundTotal} />} />
            <Stat label="Tiền phạt" value={<MoneyText value={r.penaltyTotal} />} />
            <Stat label="Doanh thu ròng" value={<MoneyText value={r.netRevenue} />} />
          </div>
          <h2 className="section-title">
            Đánh giá
            {r.reviewCount > 0
              ? ` ${r.averageRating?.toLocaleString('vi-VN', { maximumFractionDigits: 1 })} / 5 (${r.reviewCount} lượt)`
              : ''}
          </h2>
          <ReviewList eventId={eventId} />
        </>
      )}
    </PageState>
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
