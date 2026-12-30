import { Alert, Button, Descriptions, Form, Input, InputNumber, Radio, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { cashierApi } from '../../api/cashier'
import { MoneyText } from '../../components/MoneyText'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import type { CashierRegistration, ConfirmRefundPayload } from '../../types/cashier'
import { showFormError } from '../../utils/error'
import { paymentMethodLabels, toOptions } from '../../utils/labels'
import { moneyInputProps } from '../../utils/moneyInput'

export function ConfirmRefundPage() {
  const { code = '' } = useParams()
  const query = useQuery({ queryKey: ['cashier-registration', code], queryFn: () => cashierApi.registration(code) })

  return (
    <div style={{ maxWidth: 640 }}>
      <PageHeader title="Xử lý hoàn tiền" subtitle={<span className="mono">{code}</span>} />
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
                { key: 'received', label: 'Số đã thu', children: <MoneyText value={registration.amountReceived} /> },
                {
                  key: 'receipt',
                  label: 'Phiếu thu gốc',
                  children: registration.receiptCode ? (
                    <Link to={`/ledger/${registration.receiptCode}`} className="mono">
                      {registration.receiptCode}
                    </Link>
                  ) : (
                    '—'
                  ),
                },
                {
                  key: 'by',
                  label: 'Người hủy',
                  children: registration.cancelledByOrganizer
                    ? `Ban tổ chức${registration.cancelledByName ? ` (${registration.cancelledByName})` : ''}`
                    : registration.cancelledByName || 'Người tham gia',
                },
                { key: 'reason', label: 'Lý do hủy', children: registration.cancelReason || '—' },
              ]}
            />
            {registration.status === 'REFUND_PENDING' ? (
              <RefundForm registration={registration} />
            ) : (
              <Alert
                type="error"
                showIcon
                title="Lượt đăng ký này không ở trạng thái chờ hoàn tiền"
                description={<Link to="/cashier/refunds">Về danh sách chờ hoàn tiền</Link>}
              />
            )}
          </div>
        )}
      </PageState>
    </div>
  )
}

function RefundForm({ registration }: { registration: CashierRegistration }) {
  const { code, penaltyLocked } = registration
  const received = registration.amountReceived ?? 0
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [form] = Form.useForm<ConfirmRefundPayload>()
  const penalty = Form.useWatch('penaltyAmount', form) ?? 0
  const penaltyValid = penalty >= 0 && penalty <= received

  const confirm = useMutation({
    mutationFn: (values: ConfirmRefundPayload) => cashierApi.confirmRefund(code, values),
    onSuccess: ({ data, message: text }) => {
      message.success(text ?? `Đã lập phiếu chi ${data.payout.code}`)
      queryClient.invalidateQueries({ queryKey: ['cashier-refunds'] })
      queryClient.removeQueries({ queryKey: ['cashier-registration', code] })
      navigate(`/ledger/${data.payout.code}`, { replace: true })
    },
    onError: (e) => {
      showFormError(form, e)
      queryClient.invalidateQueries({ queryKey: ['cashier-registration', code] })
    },
  })

  return (
    <Form
      form={form}
      layout="vertical"
      requiredMark={false}
      initialValues={{ method: 'CASH', penaltyAmount: 0 }}
      onFinish={(v) =>
        confirm.mutate({ ...v, penaltyReason: v.penaltyAmount > 0 ? v.penaltyReason : undefined })
      }
    >
      <Form.Item
        name="penaltyAmount"
        label="Tiền phạt"
        extra={penaltyLocked ? 'Ban tổ chức hủy sự kiện nên hoàn đủ, tiền phạt khóa ở 0đ.' : undefined}
        rules={[
          { required: true, message: 'Nhập tiền phạt, tối thiểu 0đ' },
          { type: 'integer', min: 0, max: received, message: 'Tiền phạt phải từ 0đ đến số tiền đã thu' },
        ]}
      >
        <InputNumber<number>
          {...moneyInputProps}
          size="large"
          disabled={penaltyLocked}
          style={{ width: '100%', fontSize: 24 }}
        />
      </Form.Item>
      {penalty > 0 ? (
        <Form.Item
          name="penaltyReason"
          label="Lý do phạt"
          rules={[
            { required: true, whitespace: true, message: 'Nhập lý do khi có tiền phạt' },
            { max: 255, message: 'Tối đa 255 ký tự' },
          ]}
        >
          <Input />
        </Form.Item>
      ) : null}
      <div className="refund-total" aria-live="polite">
        <span className="muted">Số thực hoàn</span>
        <strong>{penaltyValid ? <MoneyText value={received - penalty} /> : '—'}</strong>
        {penaltyValid && penalty > 0 && penalty === received ? (
          <span>Không phải trả tiền; vẫn lập phiếu chi 0đ để ghi nhận tiền phạt.</span>
        ) : null}
      </div>
      <Form.Item name="method" label="Hình thức trả">
        <Radio.Group options={toOptions(paymentMethodLabels)} />
      </Form.Item>
      <Form.Item name="transactionRef" label="Mã giao dịch" rules={[{ max: 100, message: 'Tối đa 100 ký tự' }]}>
        <Input placeholder="Mã giao dịch ngân hàng, nếu chuyển khoản" />
      </Form.Item>
      <Button type="primary" size="large" htmlType="submit" loading={confirm.isPending}>
        {confirm.isPending ? 'Đang xử lý…' : 'Xác nhận đã trả'}
      </Button>
    </Form>
  )
}
