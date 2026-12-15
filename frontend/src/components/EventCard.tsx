import { Card, Space, Tag, Typography } from 'antd'
import { Link } from 'react-router-dom'
import type { EventListItem } from '../types/event'
import { formatDateTime } from '../utils/datetime'
import { fileUrl } from '../utils/fileUrl'
import { MoneyText } from './MoneyText'

export function EventCard({ event }: { event: EventListItem }) {
  return (
    <Link to={`/su-kien/${event.id}`} style={{ display: 'block' }}>
      <Card
        hoverable
        cover={
          event.coverImage ? (
            <img
              alt={event.title}
              src={fileUrl(event.coverImage)}
              style={{ height: 160, objectFit: 'cover' }}
            />
          ) : (
            <div
              style={{
                height: 160,
                background: 'linear-gradient(135deg, #1677ff22, #1677ff55)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                color: '#1677ff',
                fontWeight: 600,
              }}
            >
              EventHub
            </div>
          )
        }
      >
        <Space direction="vertical" size={4} style={{ width: '100%' }}>
          {event.categoryName ? <Tag>{event.categoryName}</Tag> : null}
          <Typography.Title level={5} style={{ margin: 0 }} ellipsis>
            {event.title}
          </Typography.Title>
          <Typography.Text type="secondary">{formatDateTime(event.startAt)}</Typography.Text>
          <Typography.Text>
            Còn {event.seatsLeft}/{event.capacity} chỗ · <MoneyText value={event.ticketPrice} />
          </Typography.Text>
        </Space>
      </Card>
    </Link>
  )
}
