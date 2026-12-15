import { Button, Card, Descriptions, Space, Spin, Tag, Typography, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { eventsApi } from '../../api/events'
import { useAuth } from '../../auth/AuthContext'
import { MoneyText } from '../../components/MoneyText'
import { EventStatusTag } from '../../components/StatusTag'
import { PageHeader } from '../../components/PageHeader'
import { formatDateTime } from '../../utils/datetime'
import { fileUrl } from '../../utils/fileUrl'
import { showApiError } from '../../utils/error'

export function EventDetailPage() {
  const { id } = useParams()
  const eventId = Number(id)
  const { isAuthenticated, user } = useAuth()
  const navigate = useNavigate()
  const qc = useQueryClient()

  const { data, isLoading } = useQuery({
    queryKey: ['event', eventId],
    queryFn: () => eventsApi.detail(eventId),
    enabled: Number.isFinite(eventId),
  })

  const registerMut = useMutation({
    mutationFn: () => eventsApi.register(eventId),
    onSuccess: (reg) => {
      message.success('Đăng ký thành công')
      qc.invalidateQueries({ queryKey: ['event', eventId] })
      navigate(`/ve-cua-toi/${reg.code}`)
    },
    onError: showApiError,
  })

  if (isLoading || !data) return <Spin />

  const canRegister =
    isAuthenticated &&
    user?.role === 'ATTENDEE' &&
    (data.status === 'PUBLISHED' || data.status === 'ONGOING')

  return (
    <div>
      <PageHeader title={data.title} extra={<EventStatusTag status={data.status} />} />
      {data.coverImage ? (
        <img
          src={fileUrl(data.coverImage)}
          alt={data.title}
          style={{ width: '100%', maxHeight: 360, objectFit: 'cover', borderRadius: 8, marginBottom: 16 }}
        />
      ) : null}
      <Card>
        <Space direction="vertical" size={16} style={{ width: '100%' }}>
          <Space wrap>
            {data.categoryName ? <Tag>{data.categoryName}</Tag> : null}
            <Tag>{data.format}</Tag>
            <Typography.Text>
              <MoneyText value={data.ticketPrice} /> · Còn {data.seatsLeft}/{data.capacity} chỗ
            </Typography.Text>
          </Space>
          <Typography.Paragraph>{data.description || 'Chưa có mô tả'}</Typography.Paragraph>
          <Descriptions column={1} size="small" bordered>
            <Descriptions.Item label="Thời gian">
              {formatDateTime(data.startAt)} → {formatDateTime(data.endAt)}
            </Descriptions.Item>
            <Descriptions.Item label="Địa điểm">{data.location || data.onlineLink || '—'}</Descriptions.Item>
            <Descriptions.Item label="Mở đăng ký">
              {formatDateTime(data.registerOpenAt)} → {formatDateTime(data.registerCloseAt)}
            </Descriptions.Item>
            <Descriptions.Item label="Giữ chỗ">{data.holdHours ?? '—'} giờ</Descriptions.Item>
            <Descriptions.Item label="Tự hủy">
              {data.selfCancelEnabled ? `Có (trước ${data.selfCancelBeforeHours ?? 0}h)` : 'Không'}
            </Descriptions.Item>
            <Descriptions.Item label="Waitlist">{data.waitlistEnabled ? 'Có' : 'Không'}</Descriptions.Item>
          </Descriptions>
          {canRegister ? (
            <Button type="primary" size="large" loading={registerMut.isPending} onClick={() => registerMut.mutate()}>
              Đăng ký tham dự
            </Button>
          ) : !isAuthenticated ? (
            <Link to={`/dang-nhap?redirect=/su-kien/${eventId}`}>
              <Button type="primary">Đăng nhập để đăng ký</Button>
            </Link>
          ) : null}
        </Space>
      </Card>
    </div>
  )
}
