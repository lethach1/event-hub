import { Alert, Button, Descriptions, Form, Input, Radio, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { cashierApi } from '../../api/cashier'
import { MoneyText } from '../../components/MoneyText'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import { RegistrationStatusTag } from '../../components/StatusTag'
import type { CashierRegistration, ConfirmPaymentPayload } from '../../types/cashier'
import { formatDateTime, formatRemaining } from '../../utils/datetime'
import { showFormError } from '../../utils/error'
import { paymentMethodLabels, toOptions } from '../../utils/labels'

export function ConfirmPaymentPage() {
  const { code = '' } = useParams()
  const query = useQuery({ queryKey: ['cashier-registration', code], queryFn: () => cashierApi.registration(code) })

  return (
    <div style={{ maxWidth: 640 }}>
      <PageHeader title="Xác nhận thu tiền" subtitle={<span className="mono">{code}</span>} />
      <PageState query={query} notFound="Không tìm thấy lượt đăng ký này.">
        {(registration) => (
          <div className="panel">
            <Descriptions
              column={1}
              size="small"
              style={{ marginBottom: 16 }}
              items={[
                { key: 'name', label: 'Người đăng ký', children: registration.attendeeName },
                {
                  key: 'contact',
                  label: 'Liên hệ',
                  children: `${registration.attendeePhone} · ${registration.attendeeEmail}`,
                },
                { key: 'event', label: 'Sự kiện', children: registration.eventTitle },
                { key: 'status', label: 'Trạng thái', children: <RegistrationStatusTag status={registration.status} /> },
                {
                  key: 'hold',
                  label: 'Hạn giữ chỗ',
                  children: `${formatDateTime(registration.holdExpiresAt)} (${formatRemaining(registration.holdExpiresAt)})`,
                },
              ]}
            />
            {registration.status === 'PENDING_PAYMENT' ? (
              <PaymentForm registration={registration} />
            ) : (
              <NotPayable registration={registration} />
            )}
          </div>
        )}
      </PageState>
    </div>
  )
}

function NotPayable({ registration }: { registration: CashierRegistration }) {
  return (
    <Alert
      type="error"
      showIcon
      title={
        registration.receiptCode
          ? 'Lượt đăng ký này đã có phiếu thu'
          : registration.status === 'EXPIRED'
            ? 'Lượt đăng ký đã hết hạn giữ chỗ, không thể thu tiền'
            : 'Lượt đăng ký này không ở trạng thái chờ thanh toán'
      }
      description={
        registration.receiptCode ? (
          <Link to={`/ledger/${registration.receiptCode}`}>Xem phiếu thu {registration.receiptCode}</Link>
        ) : (
          <Link to="/cashier">Về danh sách tra cứu</Link>
        )
      }
    />
  )
}

function PaymentForm({ registration }: { registration: CashierRegistration }) {
  const { code } = registration
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [form] = Form.useForm<ConfirmPaymentPayload>()

  const confirm = useMutation({
    mutationFn: (values: ConfirmPaymentPayload) => cashierApi.confirmPayment(code, values),
    onSuccess: ({ data, message: text }) => {
      message.success(text ?? `Đã lập phiếu thu ${data.receipt.code}`)
      queryClient.invalidateQueries({ queryKey: ['cashier-registrations'] })
      queryClient.removeQueries({ queryKey: ['cashier-registration', code] })
      navigate(`/ledger/${data.receipt.code}`, { replace: true })
    },
    onError: (e) => {
      showFormError(form, e)
      // Có thể thu ngân khác vừa thu hoặc lượt vừa hết hạn: tải lại trạng thái.
      queryClient.invalidateQueries({ queryKey: ['cashier-registration', code] })
    },
  })

  return (
    <Form
      form={form}
      layout="vertical"
      requiredMark={false}
      initialValues={{ method: 'CASH' }}
      onFinish={(v) => confirm.mutate(v)}
    >
      <div className="refund-total">
        <span className="muted">Số tiền phải thu</span>
        <strong>
          <MoneyText value={registration.amountDue} />
        </strong>
      </div>
      <Form.Item name="method" label="Hình thức">
        <Radio.Group options={toOptions(paymentMethodLabels)} />
      </Form.Item>
      <Form.Item name="transactionRef" label="Mã giao dịch" rules={[{ max: 100, message: 'Tối đa 100 ký tự' }]}>
        <Input placeholder="Mã giao dịch ngân hàng, nếu chuyển khoản" />
      </Form.Item>
      <Form.Item name="note" label="Ghi chú" rules={[{ max: 255, message: 'Tối đa 255 ký tự' }]}>
        <Input.TextArea rows={2} />
      </Form.Item>
      <Button type="primary" size="large" htmlType="submit" loading={confirm.isPending}>
        {confirm.isPending ? 'Đang xử lý…' : 'Xác nhận đã thu'}
      </Button>
    </Form>
  )
}
