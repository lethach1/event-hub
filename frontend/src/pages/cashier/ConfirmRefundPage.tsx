import { Button, Card, Descriptions, Form, Input, InputNumber, Radio, Result, Space, Spin, Typography, message } from 'antd'
import { useMutation, useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { useMemo, useState } from 'react'
import { cashierApi } from '../../api/cashier'
import { PageHeader } from '../../components/PageHeader'
import { MoneyText } from '../../components/MoneyText'
import { formatDateTime } from '../../utils/datetime'
import { showApiError } from '../../utils/error'
import type { RefundConfirm } from '../../types/cashier'

export function ConfirmRefundPage() {
  const { code = '' } = useParams()
  const [result, setResult] = useState<RefundConfirm | null>(null)
  const [penalty, setPenalty] = useState(0)

  const { data, isLoading } = useQuery({
    queryKey: ['cashier-refund', code],
    queryFn: async () => {
      const page = await cashierApi.refunds({ q: code, page: 0, size: 20 })
      return page.items.find((i) => i.code === code) ?? null
    },
    enabled: Boolean(code),
  })

  const refundAmount = useMemo(() => Math.max(0, (data?.amountDue ?? 0) - penalty), [data?.amountDue, penalty])

  const mut = useMutation({
    mutationFn: (values: {
      method: 'CASH' | 'TRANSFER'
      penaltyAmount: number
      penaltyReason?: string
      transactionRef?: string
      note?: string
    }) => cashierApi.confirmRefund(code, values),
    onSuccess: (res) => {
      message.success('Đã lập phiếu chi')
      setResult(res)
    },
    onError: showApiError,
  })

  if (isLoading) return <Spin />
  if (!data) return <Result status="404" title="Không tìm thấy đăng ký chờ hoàn" />

  if (result) {
    return (
      <div>
        <PageHeader
          title="Phiếu chi"
          extra={
            <Button className="no-print" type="primary" onClick={() => window.print()}>
              In phiếu
            </Button>
          }
        />
        <Card>
          <Descriptions bordered column={1}>
            <Descriptions.Item label="Mã PC">{result.payout.code}</Descriptions.Item>
            <Descriptions.Item label="Hoàn"><MoneyText value={result.payout.refundAmount} /></Descriptions.Item>
            <Descriptions.Item label="Phạt"><MoneyText value={result.payout.penaltyAmount} /></Descriptions.Item>
            <Descriptions.Item label="Thời gian">{formatDateTime(result.payout.createdAt)}</Descriptions.Item>
          </Descriptions>
        </Card>
        <div className="no-print" style={{ marginTop: 16 }}>
          <Link to="/thu-ngan/hoan-tien">
            <Button>Về danh sách</Button>
          </Link>
        </div>
      </div>
    )
  }

  return (
    <div>
      <PageHeader title={`Xử lý hoàn · ${code}`} />
      <Card>
        <Descriptions bordered column={1} size="small" style={{ marginBottom: 16 }}>
          <Descriptions.Item label="Người tham dự">{data.attendeeName}</Descriptions.Item>
          <Descriptions.Item label="Sự kiện">{data.eventTitle}</Descriptions.Item>
          <Descriptions.Item label="Đã thu"><MoneyText value={data.amountDue} /></Descriptions.Item>
        </Descriptions>
        <Form
          layout="vertical"
          initialValues={{ method: 'CASH', penaltyAmount: 0 }}
          onFinish={(v) => mut.mutate({ ...v, penaltyAmount: penalty })}
          style={{ maxWidth: 420 }}
        >
          <Form.Item name="method" label="Phương thức" rules={[{ required: true }]}>
            <Radio.Group
              options={[
                { value: 'CASH', label: 'Tiền mặt' },
                { value: 'TRANSFER', label: 'Chuyển khoản' },
              ]}
            />
          </Form.Item>
          <Form.Item label="Tiền phạt">
            <InputNumber
              min={0}
              max={data.amountDue}
              value={penalty}
              onChange={(v) => setPenalty(Number(v || 0))}
              style={{ width: '100%' }}
            />
          </Form.Item>
          <Form.Item name="penaltyReason" label="Lý do phạt">
            <Input />
          </Form.Item>
          <Space direction="vertical" style={{ marginBottom: 16 }}>
            <Typography.Text>
              Số hoàn: <MoneyText value={refundAmount} />
            </Typography.Text>
          </Space>
          <Form.Item name="transactionRef" label="Mã giao dịch">
            <Input />
          </Form.Item>
          <Form.Item name="note" label="Ghi chú">
            <Input.TextArea rows={2} />
          </Form.Item>
          <Button type="primary" htmlType="submit" loading={mut.isPending}>
            Xác nhận hoàn tiền
          </Button>
        </Form>
      </Card>
    </div>
  )
}
