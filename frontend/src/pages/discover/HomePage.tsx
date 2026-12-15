import { Col, Row, Spin, Typography } from 'antd'
import { useQuery } from '@tanstack/react-query'
import { eventsApi } from '../../api/events'
import { EventCard } from '../../components/EventCard'
import { EmptyState } from '../../components/EmptyState'

export function HomePage() {
  const { data, isLoading } = useQuery({ queryKey: ['home'], queryFn: eventsApi.home })
  const upcoming = data?.upcoming ?? []
  const fewSeats = upcoming.filter((e) => e.seatsLeft > 0 && e.seatsLeft <= Math.max(5, Math.ceil(e.capacity * 0.2)))

  if (isLoading) return <Spin />

  return (
    <div>
      <Typography.Title level={2}>Sắp diễn ra</Typography.Title>
      {upcoming.length === 0 ? (
        <EmptyState description="Chưa có sự kiện sắp diễn ra" />
      ) : (
        <Row gutter={[16, 16]}>
          {upcoming.slice(0, 8).map((event) => (
            <Col xs={24} sm={12} md={8} lg={6} key={event.id}>
              <EventCard event={event} />
            </Col>
          ))}
        </Row>
      )}

      <Typography.Title level={2} style={{ marginTop: 40 }}>
        Còn ít chỗ
      </Typography.Title>
      {fewSeats.length === 0 ? (
        <EmptyState description="Không có sự kiện sắp hết chỗ" />
      ) : (
        <Row gutter={[16, 16]}>
          {fewSeats.slice(0, 8).map((event) => (
            <Col xs={24} sm={12} md={8} lg={6} key={event.id}>
              <EventCard event={event} />
            </Col>
          ))}
        </Row>
      )}
    </div>
  )
}
