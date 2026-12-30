import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { checkinApi } from '../../api/checkin'
import { EmptyState } from '../../components/EmptyState'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import { EventStatusTag } from '../../components/StatusTag'
import { dayjs, formatDateTime } from '../../utils/datetime'

export function CheckinSelectPage() {
  const query = useQuery({ queryKey: ['checkin-events'], queryFn: checkinApi.events })

  return (
    <div style={{ maxWidth: 640 }}>
      <PageHeader title="Chọn sự kiện check-in" />
      <PageState query={query}>
        {(events) =>
          events.length === 0 ? (
            <EmptyState description="Không có sự kiện nào đang hoặc sắp diễn ra" />
          ) : (
            <div style={{ display: 'grid', gap: 12 }}>
              {events.map((event) => (
                <Link key={event.id} to={`/check-in/${event.id}`} className="stat">
                  <b style={{ fontSize: 17 }}>{event.title}</b> <EventStatusTag status={event.status} />
                  <span>
                    {formatDateTime(event.startAt)} – {formatDateTime(event.endAt)}
                  </span>
                  <span>
                    Mở check-in từ{' '}
                    {formatDateTime(
                      dayjs(event.startAt).subtract(event.checkinOpenMinutes ?? 0, 'minute').toISOString(),
                    )}
                  </span>
                </Link>
              ))}
            </div>
          )
        }
      </PageState>
    </div>
  )
}
