import { Alert, Button, Descriptions, Form, Input, Modal, Popconfirm, Rate, Typography, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { QRCodeSVG } from 'qrcode.react'
import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { registrationsApi } from '../../api/registrations'
import { settingsApi } from '../../api/settings'
import { MoneyText, PriceText } from '../../components/MoneyText'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import { RegistrationStatusTag } from '../../components/StatusTag'
import type { RegistrationDetail } from '../../types/registration'
import { formatDateTime, formatRemaining } from '../../utils/datetime'
import { showApiError, showFormError } from '../../utils/error'

export function TicketDetailPage() {
  const { code = '' } = useParams()
  const query = useQuery({
    queryKey: ['my-registration', code],
    queryFn: () => registrationsApi.myDetail(code),
    // Mã QR phải ẩn ngay khi vé đổi trạng thái (UC-09), vd vừa được quét ở cửa.
    refetchInterval: (q) => (q.state.data?.status === 'CONFIRMED' ? 10_000 : false),
  })

  return (
    <div style={{ maxWidth: 760 }}>
      <PageState query={query} notFound="Không tìm thấy vé này trong tài khoản của bạn.">
        {(ticket) => <TicketView ticket={ticket} />}
      </PageState>
    </div>
  )
}

function TicketView({ ticket }: { ticket: RegistrationDetail }) {
  return (
    <>
      <p style={{ marginTop: 0 }}>
        <Link to="/my-tickets">Vé của tôi</Link> <span className="muted">/ {ticket.code}</span>
      </p>
      <PageHeader title={ticket.eventTitle} extra={<RegistrationStatusTag status={ticket.status} />} />
      <div className="panel" style={{ display: 'grid', gap: 24 }}>
        <StatusSection ticket={ticket} />
        <Descriptions
          column={1}
          size="small"
          items={[
            { key: 'code', label: 'Mã đăng ký', children: <span className="mono">{ticket.code}</span> },
            {
              key: 'time',
              label: 'Thời gian',
              children: `${formatDateTime(ticket.eventStartAt)} – ${formatDateTime(ticket.eventEndAt)}`,
            },
            ticket.eventFormat === 'ONLINE'
              ? {
                  key: 'link',
                  label: 'Link tham gia',
                  children: ticket.eventOnlineLink ? (
                    <a href={ticket.eventOnlineLink} target="_blank" rel="noreferrer">
                      {ticket.eventOnlineLink}
                    </a>
                  ) : (
                    '—'
                  ),
                }
              : { key: 'location', label: 'Địa điểm', children: ticket.eventLocation || '—' },
            { key: 'amount', label: 'Phải trả', children: <PriceText value={ticket.amountDue} /> },
            { key: 'registered', label: 'Đăng ký lúc', children: formatDateTime(ticket.registeredAt) },
            ...(ticket.receiptCode
              ? [{ key: 'receipt', label: 'Phiếu thu', children: <span className="mono">{ticket.receiptCode}</span> }]
              : []),
          ]}
        />
        <TicketActions ticket={ticket} />
      </div>
    </>
  )
}

function StatusSection({ ticket }: { ticket: RegistrationDetail }) {
  switch (ticket.status) {
    case 'PENDING_PAYMENT':
      return <PaymentGuide ticket={ticket} />
    case 'CONFIRMED':
      return ticket.qrToken ? (
        <div className="ticket-qr">
          <QRCodeSVG value={ticket.qrToken} size={240} title={`Mã QR của vé ${ticket.code}`} />
          <Typography.Text copyable className="mono" style={{ fontSize: 16, fontWeight: 600 }}>
            {ticket.code}
          </Typography.Text>
        </div>
      ) : null
    case 'WAITLISTED':
      return (
        <Alert
          type="info"
          showIcon
          title={`Bạn đang ở vị trí ${ticket.waitlistPosition ?? '—'} trong danh sách chờ`}
          description="Khi có chỗ trống, hệ thống tự chuyển người đứng đầu và gửi email cho bạn."
        />
      )
    case 'CHECKED_IN':
      return (
        <>
          <Alert type="success" showIcon title={`Đã check-in lúc ${formatDateTime(ticket.checkedInAt)}`} />
          {ticket.feedbackRating ? (
            <div>
              <h2 className="section-title">Đánh giá của bạn</h2>
              <Rate disabled value={ticket.feedbackRating} />
              {ticket.feedbackComment ? <p className="description">{ticket.feedbackComment}</p> : null}
            </div>
          ) : null}
        </>
      )
    case 'REFUND_PENDING':
      return (
        <Alert
          type="warning"
          showIcon
          title="Đang chờ thu ngân xử lý hoàn tiền"
          description={
            <>
              Số đã thu: <MoneyText value={ticket.amountReceived} />
              <CancelReason ticket={ticket} />
            </>
          }
        />
      )
    case 'REFUNDED':
      return (
        <Descriptions
          title="Đã hoàn tiền"
          column={1}
          size="small"
          items={[
            { key: 'received', label: 'Số đã thu', children: <MoneyText value={ticket.amountReceived} /> },
            {
              key: 'penalty',
              label: 'Tiền phạt',
              children: (
                <span>
                  <MoneyText value={ticket.penaltyAmount} />
                  {ticket.penaltyReason ? ` (${ticket.penaltyReason})` : ''}
                </span>
              ),
            },
            { key: 'refund', label: 'Thực hoàn', children: <MoneyText value={ticket.refundAmount} /> },
            { key: 'payout', label: 'Phiếu chi', children: <span className="mono">{ticket.payoutCode}</span> },
          ]}
        />
      )
    case 'EXPIRED':
      return (
        <Alert
          type="info"
          showIcon
          title={`Đã hết hạn giữ chỗ lúc ${formatDateTime(ticket.holdExpiresAt)}`}
          description="Lượt đăng ký chưa được thanh toán đúng hạn. Bạn có thể đăng ký lại nếu sự kiện còn chỗ."
        />
      )
    case 'NO_SHOW':
      return (
        <Alert
          type="info"
          showIcon
          title={`Ghi nhận vắng mặt lúc ${formatDateTime(ticket.updatedAt)}`}
          description="Vé chưa được check-in trước khi sự kiện kết thúc."
        />
      )
    case 'CANCELLED':
      return (
        <Alert
          type="info"
          showIcon
          title={`Đã hủy lúc ${formatDateTime(ticket.updatedAt)}`}
          description={<CancelReason ticket={ticket} />}
        />
      )
  }
}

function CancelReason({ ticket }: { ticket: RegistrationDetail }) {
  return (
    <div>
      {ticket.cancelledByOrganizer ? 'Ban tổ chức đã hủy sự kiện. ' : 'Bạn đã hủy đăng ký. '}
      {ticket.cancelReason ? `Lý do: ${ticket.cancelReason}` : ''}
    </div>
  )
}

function PaymentGuide({ ticket }: { ticket: RegistrationDetail }) {
  const { data: info } = useQuery({ queryKey: ['payment-info'], queryFn: settingsApi.paymentInfo })
  return (
    <Alert
      type="warning"
      showIcon
      title={`Thanh toán trước ${formatDateTime(ticket.holdExpiresAt)} (còn ${formatRemaining(ticket.holdExpiresAt)})`}
      description={
        <>
          <p style={{ marginTop: 0 }}>
            Số tiền: <strong><MoneyText value={ticket.amountDue} /></strong>. Nộp tiền mặt tại quầy thu ngân và đọc mã
            đăng ký, hoặc chuyển khoản:
          </p>
          {info ? (
            <Descriptions
              column={1}
              size="small"
              items={[
                { key: 'bank', label: 'Ngân hàng', children: info.bankName },
                {
                  key: 'account',
                  label: 'Số tài khoản',
                  children: <Typography.Text copyable>{info.accountNo}</Typography.Text>,
                },
                { key: 'name', label: 'Chủ tài khoản', children: info.accountName },
                {
                  key: 'note',
                  label: 'Nội dung',
                  children: (info.transferNoteTemplate || '{code}').replace('{code}', ticket.code),
                },
              ]}
            />
          ) : null}
          <p style={{ marginBottom: 0 }}>Vé QR được gửi sau khi thu ngân xác nhận đã nhận tiền.</p>
        </>
      }
    />
  )
}

function TicketActions({ ticket }: { ticket: RegistrationDetail }) {
  const queryClient = useQueryClient()
  const [cancelOpen, setCancelOpen] = useState(false)
  const [form] = Form.useForm<{ reason?: string }>()

  const refresh = () => {
    queryClient.invalidateQueries({ queryKey: ['my-registration', ticket.code] })
    queryClient.invalidateQueries({ queryKey: ['my-registrations'] })
    queryClient.invalidateQueries({ queryKey: ['event', ticket.eventId] })
  }
  const cancel = useMutation({
    mutationFn: (reason?: string) => registrationsApi.cancel(ticket.code, reason),
    onSuccess: () => {
      message.success('Đã hủy đăng ký')
      setCancelOpen(false)
      refresh()
    },
    onError: (e) => {
      showFormError(form, e)
      refresh()
    },
  })
  const leave = useMutation({
    mutationFn: () => registrationsApi.leaveWaitlist(ticket.code),
    onSuccess: () => {
      message.success('Đã rời danh sách chờ')
      refresh()
    },
    onError: (e) => {
      showApiError(e)
      refresh()
    },
  })

  const paid = Boolean(ticket.receiptCode)
  return (
    <div style={{ display: 'flex', flexWrap: 'wrap', alignItems: 'center', gap: 12 }}>
      {ticket.canFeedback ? (
        <Link to={`/my-tickets/${ticket.code}/feedback`}>
          <Button type="primary">Đánh giá sự kiện</Button>
        </Link>
      ) : null}
      {ticket.canCancel && ticket.status === 'WAITLISTED' ? (
        <Popconfirm title="Rời danh sách chờ?" okText="Rời" cancelText="Ở lại" onConfirm={() => leave.mutate()}>
          <Button danger loading={leave.isPending}>
            Rời danh sách chờ
          </Button>
        </Popconfirm>
      ) : null}
      {ticket.canCancel && ticket.status !== 'WAITLISTED' ? (
        <>
          <Button danger onClick={() => setCancelOpen(true)}>
            {ticket.status === 'CONFIRMED' ? 'Hủy vé' : 'Hủy đăng ký'}
          </Button>
          {ticket.cancelDeadline ? (
            <span className="muted">Tự hủy được đến {formatDateTime(ticket.cancelDeadline)}</span>
          ) : null}
        </>
      ) : null}
      {/* Sự kiện bị ẩn không còn trang công khai, dù vé vẫn dùng được. */}
      {ticket.eventPageVisible ? <Link to={`/events/${ticket.eventId}`}>Xem trang sự kiện</Link> : null}

      <Modal title="Hủy đăng ký" open={cancelOpen} onCancel={() => setCancelOpen(false)} footer={null} destroyOnHidden>
        <Alert
          type="warning"
          showIcon
          style={{ marginBottom: 16 }}
          title={
            paid
              ? 'Vé hết hiệu lực ngay sau khi hủy. Tiền phạt (nếu có) do ban tổ chức quyết định khi hoàn tiền.'
              : 'Chỗ của bạn được nhường cho người khác ngay sau khi hủy.'
          }
        />
        <Form form={form} layout="vertical" onFinish={(v) => cancel.mutate(v.reason)}>
          <Form.Item
            name="reason"
            label="Lý do hủy (không bắt buộc)"
            rules={[{ max: 255, message: 'Lý do hủy tối đa 255 ký tự' }]}
          >
            <Input.TextArea rows={3} />
          </Form.Item>
          <Button type="primary" danger htmlType="submit" loading={cancel.isPending} block>
            {cancel.isPending ? 'Đang xử lý…' : 'Xác nhận hủy'}
          </Button>
        </Form>
      </Modal>
    </div>
  )
}
