import { Card, List, Spin, Typography } from 'antd'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { checkinApi } from '../../api/checkin'
import { PageHeader } from '../../components/PageHeader'
import { EventStatusTag } from '../../components/StatusTag'
import { formatDateTime } from '../../utils/datetime'

export function CheckinSelectPage() {
  const { data, isLoading } = useQuery({ queryKey: ['checkin-events'], queryFn: checkinApi.events })

  return (
    <div>
      <PageHeader title="Chọn sự kiện check-in" subtitle="Ưu tiên dùng trên điện thoại" />
      {isLoading ? (
        <Spin />
      ) : (
        <List
          grid={{ gutter: 16, xs: 1, sm: 1, md: 2 }}
          dataSource={data ?? []}
          renderItem={(item) => (
            <List.Item>
              <Link to={`/check-in/${item.id}`}>
                <Card hoverable>
                  <Typography.Title level={5}>{item.title}</Typography.Title>
                  <Typography.Paragraph type="secondary">{formatDateTime(item.startAt)}</Typography.Paragraph>
                  <EventStatusTag status={item.status} />
                </Card>
              </Link>
            </List.Item>
          )}
        />
      )}
    </div>
  )
}
