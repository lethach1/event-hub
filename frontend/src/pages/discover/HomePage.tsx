import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { eventsApi } from '../../api/events'
import { EmptyState } from '../../components/EmptyState'
import { EventCard } from '../../components/EventCard'
import { PageState } from '../../components/PageState'
import { useOrganization } from '../../utils/useOrganization'
import type { EventListItem } from '../../types/event'

export function HomePage() {
  const query = useQuery({ queryKey: ['home'], queryFn: eventsApi.home })
  const org = useOrganization()

  return (
    <>
      <section className="intro">
        <h1>{org?.name || 'EventHub'}</h1>
        <p className="muted" style={{ margin: 0, fontSize: 17 }}>
          Đăng ký, giữ chỗ và nhận vé cho các sự kiện của chúng tôi tại một nơi.
        </p>
      </section>
      <PageState query={query}>
        {(home) => (
          <>
            <EventSection
              title="Sự kiện sắp diễn ra"
              moreTo="/events"
              events={home.upcoming}
              empty="Chưa có sự kiện nào đang mở đăng ký. Mời bạn quay lại sau."
            />
            {home.fewSeats.length > 0 ? (
              <EventSection title="Sắp hết chỗ" moreTo="/events?hasSeats=1" events={home.fewSeats} />
            ) : null}
          </>
        )}
      </PageState>
    </>
  )
}

function EventSection({
  title,
  moreTo,
  events,
  empty,
}: {
  title: string
  moreTo: string
  events: EventListItem[]
  empty?: string
}) {
  return (
    <section style={{ marginBottom: 40 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline' }}>
        <h2 className="section-title">{title}</h2>
        <Link to={moreTo}>Xem tất cả</Link>
      </div>
      {events.length === 0 ? (
        <EmptyState description={empty} />
      ) : (
        <div className="event-grid">
          {events.map((event) => (
            <EventCard key={event.id} event={event} />
          ))}
        </div>
      )}
    </section>
  )
}
