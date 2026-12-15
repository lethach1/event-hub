import { Button, Card, Descriptions, Form, Input, Spin, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useParams } from 'react-router-dom'
import { ledgerApi } from '../../api/ledger'
import { useAuth } from '../../auth/AuthContext'
import { PageHeader } from '../../components/PageHeader'
import { MoneyText } from '../../components/MoneyText'
import { formatDateTime } from '../../utils/datetime'
import { showApiError } from '../../utils/error'

export function VoucherDetailPage() {
  const { voucherCode = '' } = useParams()
  const { user } = useAuth()
  const qc = useQueryClient()

  const { data, isLoading } = useQuery({
    queryKey: ['ledger-item', voucherCode],
    queryFn: () => ledgerApi.detail(voucherCode),
    enabled: Boolean(voucherCode),
  })

  const mut = useMutation({
    mutationFn: (adjustmentNote: string) => ledgerApi.updateNote(voucherCode, adjustmentNote),
    onSuccess: () => {
      message.success('Đã cập nhật ghi chú')
      qc.invalidateQueries({ queryKey: ['ledger-item', voucherCode] })
    },
    onError: showApiError,
  })

  if (isLoading || !data) return <Spin />

  return (
    <div>
      <PageHeader title={`Phiếu ${data.voucherCode}`} />
      <Card>
        <Descriptions bordered column={1}>
          <Descriptions.Item label="Loại">{data.voucherType}</Descriptions.Item>
          <Descriptions.Item label="Mã ĐK">{data.registrationCode || '—'}</Descriptions.Item>
          <Descriptions.Item label="Số tiền"><MoneyText value={data.amount} /></Descriptions.Item>
          <Descriptions.Item label="Hoàn"><MoneyText value={data.refundAmount} /></Descriptions.Item>
          <Descriptions.Item label="Phạt"><MoneyText value={data.penaltyAmount} /></Descriptions.Item>
          <Descriptions.Item label="Phương thức">{data.method}</Descriptions.Item>
          <Descriptions.Item label="Ghi chú ĐC">{data.adjustmentNote || '—'}</Descriptions.Item>
          <Descriptions.Item label="Thời gian">{formatDateTime(data.createdAt)}</Descriptions.Item>
        </Descriptions>
        {user?.role === 'ADMIN' ? (
          <Form
            style={{ marginTop: 16, maxWidth: 480 }}
            layout="vertical"
            initialValues={{ adjustmentNote: data.adjustmentNote || '' }}
            onFinish={(v) => mut.mutate(v.adjustmentNote)}
          >
            <Form.Item name="adjustmentNote" label="Ghi chú điều chỉnh" rules={[{ required: true, max: 500 }]}>
              <Input.TextArea rows={3} />
            </Form.Item>
            <Button type="primary" htmlType="submit" loading={mut.isPending}>
              Lưu ghi chú
            </Button>
          </Form>
        ) : null}
      </Card>
    </div>
  )
}
