import { Alert, Button, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { eventsApi } from '../../api/events'
import { useAuth } from '../../auth/AuthContext'
import { EventCover } from '../../components/EventCover'
import { PriceText } from '../../components/MoneyText'
import { NotFoundPage } from '../../components/NotFoundPage'
import { PageState } from '../../components/PageState'
import { ReviewList } from '../../components/ReviewList'
import { EventStatusTag } from '../../components/StatusTag'
import type { EventDetail } from '../../types/event'
import { formatDateTime } from '../../utils/datetime'
import { showApiError } from '../../utils/error'
import { formatLabels } from '../../utils/labels'
import { registerAction } from './registerAction'

const NOT_FOUND = 'Sự kiện không tồn tại hoặc không còn hiển thị.'

export function EventDetailPage() {
  const eventId = Number(useParams().id)
  const valid = Number.isInteger(eventId) && eventId > 0
  const { user } = useAuth()
  const query = useQuery({
    // Nút hành động phụ thuộc người xem nên mỗi người một bản dữ liệu.
    queryKey: ['event', eventId, user?.id ?? 'guest'],
    queryFn: () => eventsApi.detail(eventId),
    enabled: valid,
  })

  if (!valid) return <NotFoundPage message={NOT_FOUND} />
  return (
    <PageState query={query} notFound={NOT_FOUND}>
      {(event) => <EventView event={event} />}
    </PageState>
  )
}

function EventView({ event }: { event: EventDetail }) {
  return (
    <>
      <p style={{ marginTop: 0 }}>
        <Link to="/events">Sự kiện</Link> <span className="muted">/ {event.title}</span>
      </p>
      <div className="event-detail">
        <div>
          <div className="cover cover-wide">
            <EventCover event={event} />
          </div>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center', margin: '20px 0 4px' }}>
            <span className="muted">{event.categoryName}</span>
            <EventStatusTag status={event.status} />
          </div>
          <h1 style={{ margin: 0, fontSize: 32, lineHeight: 1.25 }}>{event.title}</h1>
          <dl className="event-facts">
            <Fact label="Bắt đầu" value={formatDateTime(event.startAt)} />
            <Fact label="Kết thúc" value={formatDateTime(event.endAt)} />
            {event.format === 'ONLINE' ? (
              <div>
                <dt>Link tham gia</dt>
                <dd>
                  {event.onlineLink ? (
                    <a href={event.onlineLink} target="_blank" rel="noreferrer">
                      {event.onlineLink}
                    </a>
                  ) : (
                    '—'
                  )}
                </dd>
              </div>
            ) : (
              <Fact label="Địa điểm" value={event.location || '—'} />
            )}
          </dl>
          {event.status === 'CANCELLED' ? (
            <Alert
              type="error"
              showIcon
              style={{ marginBottom: 24 }}
              title="Sự kiện đã bị hủy"
              description={event.cancelReason}
            />
          ) : null}
          <h2 className="section-title">Mô tả</h2>
          <p className="description">{event.description || 'Ban tổ chức chưa nhập mô tả.'}</p>
          {event.status === 'COMPLETED' ? (
            <section style={{ marginTop: 32 }}>
              <h2 className="section-title">
                Đánh giá{' '}
                {event.reviewCount > 0 ? (
                  <span className="muted" style={{ fontWeight: 400 }}>
                    {event.averageRating?.toLocaleString('vi-VN', { maximumFractionDigits: 1 })} / 5 ·{' '}
                    {event.reviewCount} lượt
                  </span>
                ) : null}
              </h2>
              <ReviewList eventId={event.id} />
            </section>
          ) : null}
        </div>
        <aside style={{ display: 'grid', gap: 16 }}>
          <RegisterPanel event={event} />
          <PolicyPanel event={event} />
        </aside>
      </div>
    </>
  )
}

function Fact({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt>{label}</dt>
      <dd>{value}</dd>
    </div>
  )
}

function RegisterPanel({ event }: { event: EventDetail }) {
  return (
    <section className="panel" aria-label="Đăng ký">
      <span className="muted">Giá vé</span>
      <div className="price-large">
        <PriceText value={event.ticketPrice} />
      </div>
      <dl style={{ margin: '12px 0 16px' }}>
        <Row label="Sức chứa" value={`${event.capacity} chỗ`} />
        <Row label="Còn lại" value={`${event.seatsLeft} chỗ`} />
        <Row label="Mở đăng ký" value={formatDateTime(event.registerOpenAt)} />
        <Row label="Hạn đăng ký" value={formatDateTime(event.registerCloseAt ?? event.startAt)} />
        <Row label="Hình thức" value={formatLabels[event.format]} />
      </dl>
      <RegisterButton event={event} />
    </section>
  )
}

function Row({ label, value }: { label: string; value: string }) {
  return (
    <div className="fact-row">
      <dt>{label}</dt>
      <dd>{value}</dd>
    </div>
  )
}

function RegisterButton({ event }: { event: EventDetail }) {
  const { user } = useAuth()
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const register = useMutation({
    mutationFn: () => eventsApi.register(event.id),
    onSuccess: ({ data, message: text }) => {
      message.success(text ?? 'Đăng ký thành công')
      queryClient.invalidateQueries({ queryKey: ['event', event.id] })
      queryClient.invalidateQueries({ queryKey: ['my-registrations'] })
      navigate(`/my-tickets/${data.code}`)
    },
    onError: (e) => {
      showApiError(e)
      // Hết chỗ hoặc đóng đăng ký trong lúc đang xem: tải lại để nút hiện đúng.
      queryClient.invalidateQueries({ queryKey: ['event', event.id] })
    },
  })

  const action = registerAction(event, user?.role)
  switch (action.kind) {
    case 'hidden':
      return null
    case 'login':
      return (
        <Link to={`/login?redirect=${encodeURIComponent(`/events/${event.id}`)}`}>
          <Button type="primary" size="large" block>
            {action.label}
          </Button>
        </Link>
      )
    case 'ticket':
      return (
        <Link to={`/my-tickets/${action.code}`}>
          <Button type="primary" size="large" block>
            {action.label}
          </Button>
        </Link>
      )
    case 'disabled':
      return (
        <Button size="large" block disabled>
          {action.label}
        </Button>
      )
    case 'register':
      return (
        <Button type="primary" size="large" block loading={register.isPending} onClick={() => register.mutate()}>
          {register.isPending ? 'Đang xử lý…' : action.label}
        </Button>
      )
  }
}

function PolicyPanel({ event }: { event: EventDetail }) {
  const paid = event.ticketPrice > 0
  const hours = event.selfCancelBeforeHours ?? 0
  return (
    <section className="panel">
      <h2 className="section-title">Chính sách của sự kiện</h2>
      <div style={{ display: 'grid', gap: 8 }}>
        {paid ? <span>Giữ chỗ {event.holdHours} giờ để chờ thanh toán.</span> : null}
        <span>
          {!event.selfCancelEnabled
            ? 'Không hỗ trợ tự hủy vé, liên hệ ban tổ chức khi cần.'
            : hours > 0
              ? `Tự hủy được đến ${hours} giờ trước giờ bắt đầu.`
              : 'Tự hủy được đến giờ bắt đầu.'}
        </span>
        <span>{event.waitlistEnabled ? 'Có danh sách chờ khi hết chỗ.' : 'Không có danh sách chờ.'}</span>
        {paid && event.selfCancelEnabled ? (
          <span>Tiền phạt khi hủy do ban tổ chức quyết định lúc hoàn tiền.</span>
        ) : null}
      </div>
    </section>
  )
}
