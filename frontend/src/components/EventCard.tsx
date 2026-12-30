import { Link } from 'react-router-dom'
import type { EventListItem } from '../types/event'
import { formatDateTime } from '../utils/datetime'
import { EventCover } from './EventCover'
import { PriceText } from './MoneyText'

export function EventCard({ event }: { event: EventListItem }) {
  return (
    <Link to={`/events/${event.id}`} className="event-card">
      <div className="cover">
        <EventCover event={event} />
        <div className="date-badge" aria-hidden>
          <strong>{formatDateTime(event.startAt, 'DD')}</strong>
          Tháng {formatDateTime(event.startAt, 'M')}
        </div>
      </div>
      <div className="event-card-body">
        <span className="muted">{event.categoryName}</span>
        <h3>{event.title}</h3>
        <span className="muted">{formatDateTime(event.startAt)}</span>
        <span className="muted">{event.format === 'ONLINE' ? 'Online' : event.location}</span>
        <div className="event-card-foot">
          <strong>
            <PriceText value={event.ticketPrice} />
          </strong>
          <span className="muted">{event.seatsLeft > 0 ? `Còn ${event.seatsLeft} chỗ` : 'Đã đủ chỗ'}</span>
        </div>
      </div>
    </Link>
  )
}
