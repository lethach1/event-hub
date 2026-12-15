import { Card, Col, Row, Statistic, Table, Typography } from 'antd'
import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router-dom'
import { adminApi } from '../../api/admin'
import { PageHeader } from '../../components/PageHeader'
import { MoneyText } from '../../components/MoneyText'
import { formatDateTime } from '../../utils/datetime'
import type { EventListItem } from '../../types/event'

export function AdminDashboardPage() {
  const { data, isLoading } = useQuery({
    queryKey: ['admin-dashboard'],
    queryFn: () => adminApi.dashboard(),
  })

  const { data: upcoming } = useQuery({
    queryKey: ['admin-upcoming'],
    queryFn: () => adminApi.events.list({ page: 0, size: 5 }),
  })

  return (
    <div>
      <PageHeader title="Dashboard" />
      <Row gutter={[16, 16]}>
        <Col xs={12} md={6}>
          <Card loading={isLoading}>
            <Statistic title="User active" value={data?.activeUsers ?? 0} />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card loading={isLoading}>
            <Statistic title="Sự kiện published" value={data?.publishedEvents ?? 0} />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card loading={isLoading}>
            <Statistic title="Đăng ký" value={data?.totalRegistrations ?? 0} />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card loading={isLoading}>
            <Statistic title="Check-in" value={data?.checkedIn ?? 0} />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card loading={isLoading}>
            <Statistic title="Thu" valueRender={() => <MoneyText value={data?.receiptTotal} />} />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card loading={isLoading}>
            <Statistic title="Hoàn" valueRender={() => <MoneyText value={data?.payoutRefundTotal} />} />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card loading={isLoading}>
            <Statistic title="Phạt" valueRender={() => <MoneyText value={data?.penaltyTotal} />} />
          </Card>
        </Col>
        <Col xs={12} md={6}>
          <Card loading={isLoading}>
            <Statistic title="Doanh thu ròng" valueRender={() => <MoneyText value={data?.netRevenue} />} />
          </Card>
        </Col>
      </Row>

      <Typography.Title level={4} style={{ marginTop: 32 }}>
        Sự kiện gần đây
      </Typography.Title>
      <Table<EventListItem>
        rowKey="id"
        dataSource={upcoming?.items ?? []}
        pagination={false}
        columns={[
          {
            title: 'Tiêu đề',
            dataIndex: 'title',
            render: (t, row) => <Link to={`/quan-tri/su-kien/${row.id}`}>{t}</Link>,
          },
          { title: 'Bắt đầu', dataIndex: 'startAt', render: (v) => formatDateTime(v) },
          {
            title: 'Chỗ',
            render: (_, r) => `${r.seatsUsed}/${r.capacity}`,
          },
          { title: 'Trạng thái', dataIndex: 'status' },
        ]}
      />
    </div>
  )
}
