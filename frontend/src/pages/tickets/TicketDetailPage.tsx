import { Alert, Button, Card, Descriptions, Modal, Space, Spin, Typography, Form, Input, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { QRCodeSVG } from 'qrcode.react'
import { registrationsApi } from '../../api/registrations'
import { settingsApi } from '../../api/settings'
import { PageHeader } from '../../components/PageHeader'
import { RegistrationStatusTag } from '../../components/StatusTag'
import { MoneyText } from '../../components/MoneyText'
import { formatDateTime } from '../../utils/datetime'
import { showApiError } from '../../utils/error'
import { useState } from 'react'

export function TicketDetailPage() {
  const { code = '' } = useParams()
  const qc = useQueryClient()
  const [cancelOpen, setCancelOpen] = useState(false)

  const { data, isLoading } = useQuery({
    queryKey: ['my-registration', code],
    queryFn: () => registrationsApi.myDetail(code),
    enabled: Boolean(code),
  })

  const { data: paymentInfo } = useQuery({
    queryKey: ['payment-info'],
    queryFn: settingsApi.paymentInfo,
    enabled: data?.status === 'PENDING_PAYMENT',
  })

  const cancelMut = useMutation({
    mutationFn: (reason?: string) => registrationsApi.cancel(code, reason),
    onSuccess: () => {
      message.success('Đã hủy đăng ký')
      setCancelOpen(false)
      qc.invalidateQueries({ queryKey: ['my-registration', code] })
      qc.invalidateQueries({ queryKey: ['my-registrations'] })
    },
    onError: showApiError,
  })

  const leaveMut = useMutation({
    mutationFn: () => registrationsApi.leaveWaitlist(code),
    onSuccess: () => {
      message.success('Đã rời danh sách chờ')
      qc.invalidateQueries({ queryKey: ['my-registration', code] })
      qc.invalidateQueries({ queryKey: ['my-registrations'] })
    },
    onError: showApiError,
  })

  if (isLoading || !data) return <Spin />

  const showQr = data.status === 'CONFIRMED' && data.qrToken

  return (
    <div>
      <PageHeader
        title={`Vé ${data.code}`}
        extra={<RegistrationStatusTag status={data.status} />}
      />
      <Card>
        <Descriptions bordered column={1} size="small">
          <Descriptions.Item label="Sự kiện">{data.eventTitle}</Descriptions.Item>
          <Descriptions.Item label="Thời gian">
            {formatDateTime(data.eventStartAt)} → {formatDateTime(data.eventEndAt)}
          </Descriptions.Item>
          <Descriptions.Item label="Địa điểm">{data.eventLocation || '—'}</Descriptions.Item>
          <Descriptions.Item label="Số tiền"><MoneyText value={data.amountDue} /></Descriptions.Item>
          <Descriptions.Item label="Hạn giữ chỗ">{formatDateTime(data.holdExpiresAt)}</Descriptions.Item>
        </Descriptions>

        {data.status === 'PENDING_PAYMENT' && paymentInfo ? (
          <Alert
            style={{ marginTop: 16 }}
            type="warning"
            showIcon
            message="Hướng dẫn chuyển khoản"
            description={
              <div>
                <div>{paymentInfo.bankName} · {paymentInfo.accountNo} · {paymentInfo.accountName}</div>
                <div>Nội dung: {(paymentInfo.transferNoteTemplate || '{code}').replace('{code}', data.code)}</div>
                <div>{paymentInfo.orgName}</div>
              </div>
            }
          />
        ) : null}

        {showQr ? (
          <div style={{ marginTop: 24, textAlign: 'center' }}>
            <QRCodeSVG value={data.qrToken!} size={220} />
            <Typography.Paragraph copyable style={{ marginTop: 12 }}>
              {data.code}
            </Typography.Paragraph>
          </div>
        ) : null}

        <Space style={{ marginTop: 24 }} wrap className="no-print">
          {data.status === 'WAITLISTED' ? (
            <Button danger loading={leaveMut.isPending} onClick={() => leaveMut.mutate()}>
              Rời danh sách chờ
            </Button>
          ) : null}
          {['PENDING_PAYMENT', 'CONFIRMED', 'WAITLISTED'].includes(data.status) ? (
            <Button danger onClick={() => setCancelOpen(true)}>
              Hủy đăng ký
            </Button>
          ) : null}
          {data.status === 'CHECKED_IN' ? (
            <Link to={`/ve-cua-toi/${data.code}/danh-gia`}>
              <Button type="primary">Đánh giá</Button>
            </Link>
          ) : null}
        </Space>
      </Card>

      <Modal
        title="Hủy đăng ký"
        open={cancelOpen}
        onCancel={() => setCancelOpen(false)}
        footer={null}
      >
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16 }}
          message="Phạt hủy (nếu có) do BTC quyết định khi hoàn tiền."
        />
        <Form
          layout="vertical"
          onFinish={(v) => cancelMut.mutate(v.reason)}
        >
          <Form.Item name="reason" label="Lý do" rules={[{ required: true, min: 5 }]}>
            <Input.TextArea rows={3} />
          </Form.Item>
          <Button type="primary" danger htmlType="submit" loading={cancelMut.isPending} block>
            Xác nhận hủy
          </Button>
        </Form>
      </Modal>
    </div>
  )
}
