import { Button, Card, Descriptions, Form, Input, Radio, Result, Spin, message } from 'antd'
import { useMutation, useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { useState } from 'react'
import { cashierApi } from '../../api/cashier'
import { PageHeader } from '../../components/PageHeader'
import { MoneyText } from '../../components/MoneyText'
import { formatDateTime } from '../../utils/datetime'
import { showApiError } from '../../utils/error'
import type { PaymentConfirm } from '../../types/cashier'

export function ConfirmPaymentPage() {
  const { code = '' } = useParams()
  const [result, setResult] = useState<PaymentConfirm | null>(null)

  const { data, isLoading } = useQuery({
    queryKey: ['cashier-reg', code],
    queryFn: async () => {
      const page = await cashierApi.registrations({ q: code, page: 0, size: 20 })
      return page.items.find((i) => i.code === code) ?? null
    },
    enabled: Boolean(code),
  })

  const mut = useMutation({
    mutationFn: (values: { method: 'CASH' | 'TRANSFER'; transactionRef?: string; note?: string }) =>
      cashierApi.confirmPayment(code, values),
    onSuccess: (res) => {
      message.success('Đã lập phiếu thu')
      setResult(res)
    },
    onError: showApiError,
  })

  if (isLoading) return <Spin />
  if (!data) return <Result status="404" title="Không tìm thấy đăng ký" />

  if (result) {
    return (
      <div>
        <PageHeader
          title="Phiếu thu"
          extra={
            <Button className="no-print" type="primary" onClick={() => window.print()}>
              In phiếu
            </Button>
          }
        />
        <Card className="print-area">
          <Descriptions bordered column={1}>
            <Descriptions.Item label="Mã PT">{result.receipt.code}</Descriptions.Item>
            <Descriptions.Item label="Mã đăng ký">{result.receipt.registrationCode}</Descriptions.Item>
            <Descriptions.Item label="Số tiền"><MoneyText value={result.receipt.amount} /></Descriptions.Item>
            <Descriptions.Item label="Phương thức">{result.receipt.method}</Descriptions.Item>
            <Descriptions.Item label="Tham chiếu">{result.receipt.transactionRef || '—'}</Descriptions.Item>
            <Descriptions.Item label="Thời gian">{formatDateTime(result.receipt.createdAt)}</Descriptions.Item>
          </Descriptions>
        </Card>
        <div className="no-print" style={{ marginTop: 16 }}>
          <Link to="/thu-ngan">
            <Button>Về tra cứu</Button>
          </Link>
        </div>
      </div>
    )
  }

  return (
    <div>
      <PageHeader title={`Xác nhận thu · ${code}`} />
      <Card>
        <Descriptions bordered column={1} size="small" style={{ marginBottom: 16 }}>
          <Descriptions.Item label="Người tham dự">{data.attendeeName}</Descriptions.Item>
          <Descriptions.Item label="Sự kiện">{data.eventTitle}</Descriptions.Item>
          <Descriptions.Item label="Số tiền"><MoneyText value={data.amountDue} /></Descriptions.Item>
        </Descriptions>
        <Form
          layout="vertical"
          initialValues={{ method: 'CASH' }}
          onFinish={(v) => mut.mutate(v)}
          style={{ maxWidth: 420 }}
        >
          <Form.Item label="Số tiền">
            <Input disabled value={data.amountDue} />
          </Form.Item>
          <Form.Item name="method" label="Phương thức" rules={[{ required: true }]}>
            <Radio.Group
              options={[
                { value: 'CASH', label: 'Tiền mặt' },
                { value: 'TRANSFER', label: 'Chuyển khoản' },
              ]}
            />
          </Form.Item>
          <Form.Item name="transactionRef" label="Mã giao dịch">
            <Input />
          </Form.Item>
          <Form.Item name="note" label="Ghi chú">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Button type="primary" htmlType="submit" loading={mut.isPending}>
            Xác nhận thu tiền
          </Button>
        </Form>
      </Card>
    </div>
  )
}
