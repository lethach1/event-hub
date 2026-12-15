import { Button, Card, Col, Row, Statistic, Table, message } from 'antd'
import { useQuery } from '@tanstack/react-query'
import { useParams, useSearchParams } from 'react-router-dom'
import { adminApi } from '../../api/admin'
import { PageHeader } from '../../components/PageHeader'
import { RegistrationStatusTag } from '../../components/StatusTag'
import { MoneyText } from '../../components/MoneyText'
import { formatDateTime } from '../../utils/datetime'
import { downloadBlob } from '../../utils/download'
import { showApiError } from '../../utils/error'
import type { RegistrationStatus } from '../../types/enums'
import type { RegistrationListItem } from '../../types/registration'

export function AdminEventRegistrationsPage() {
  const { id = '' } = useParams()
  const eventId = Number(id)
  const [params, setParams] = useSearchParams()
  const page = Number(params.get('page') || '0')

  const { data, isLoading } = useQuery({
    queryKey: ['admin-regs', eventId, page],
    queryFn: () => adminApi.events.registrations(eventId, { page, size: 20 }),
    enabled: Number.isFinite(eventId),
  })

  const { data: report } = useQuery({
    queryKey: ['admin-event-report', eventId],
    queryFn: () => adminApi.events.report(eventId),
    enabled: Number.isFinite(eventId),
  })

  const exportRegs = async () => {
    try {
      const blob = await adminApi.events.exportRegistrations(eventId)
      downloadBlob(blob, `registrations-event-${eventId}.xlsx`)
      message.success('Đã tải Excel đăng ký')
    } catch (e) {
      showApiError(e)
    }
  }

  const exportReport = async () => {
    try {
      const blob = await adminApi.events.exportReport(eventId)
      downloadBlob(blob, `report-event-${eventId}.xlsx`)
      message.success('Đã tải báo cáo')
    } catch (e) {
      showApiError(e)
    }
  }

  return (
    <div>
      <PageHeader
        title="Người đăng ký"
        extra={
          <>
            <Button onClick={exportRegs}>Export ĐK</Button>
            <Button onClick={exportReport} style={{ marginLeft: 8 }}>
              Export báo cáo
            </Button>
          </>
        }
      />

      {report ? (
        <Row gutter={[16, 16]} style={{ marginBottom: 16 }}>
          <Col xs={12} md={4}><Card><Statistic title="Confirmed" value={report.confirmed} /></Card></Col>
          <Col xs={12} md={4}><Card><Statistic title="Check-in" value={report.checkedIn} /></Card></Col>
          <Col xs={12} md={4}><Card><Statistic title="No-show" value={report.noShow} /></Card></Col>
          <Col xs={12} md={4}><Card><Statistic title="Cancelled" value={report.cancelled} /></Card></Col>
          <Col xs={12} md={4}><Card><Statistic title="Waitlist" value={report.waitlisted} /></Card></Col>
          <Col xs={12} md={4}><Card><Statistic title="Net" valueRender={() => <MoneyText value={report.netRevenue} />} /></Card></Col>
        </Row>
      ) : null}

      <Table<RegistrationListItem>
        rowKey="code"
        loading={isLoading}
        dataSource={data?.items}
        pagination={{
          current: page + 1,
          pageSize: 20,
          total: data?.totalElements,
          onChange: (p) => setParams({ page: String(p - 1) }),
        }}
        columns={[
          { title: 'Mã', dataIndex: 'code' },
          { title: 'Trạng thái', dataIndex: 'status', render: (s: RegistrationStatus) => <RegistrationStatusTag status={s} /> },
          { title: 'Số tiền', dataIndex: 'amountDue', render: (v: number) => <MoneyText value={v} /> },
          { title: 'Đăng ký', dataIndex: 'registeredAt', render: (v) => formatDateTime(v) },
        ]}
      />
    </div>
  )
}
