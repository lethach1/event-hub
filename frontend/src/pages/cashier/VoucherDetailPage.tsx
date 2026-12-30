import { Button, Form, Input, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useParams } from 'react-router-dom'
import { ledgerApi } from '../../api/ledger'
import { useAuth } from '../../auth/AuthContext'
import { PageState } from '../../components/PageState'
import { VoucherView } from '../../components/VoucherView'
import type { LedgerItem } from '../../types/cashier'
import { showFormError } from '../../utils/error'

export function VoucherDetailPage() {
  const { voucherCode = '' } = useParams()
  const { user } = useAuth()
  const query = useQuery({ queryKey: ['voucher', voucherCode], queryFn: () => ledgerApi.detail(voucherCode) })

  return (
    <div style={{ maxWidth: 760 }}>
      <PageState query={query} notFound="Không tìm thấy phiếu này.">
        {(voucher) => (
          <>
            <VoucherView
              voucher={voucher}
              actions={
                <Link to="/ledger">
                  <Button>Về sổ thu chi</Button>
                </Link>
              }
            />
            {user?.role === 'ADMIN' ? <AdjustmentForm voucher={voucher} /> : null}
          </>
        )}
      </PageState>
    </div>
  )
}

/** Phiếu không sửa, không xóa được; Admin chỉ bổ sung ghi chú điều chỉnh (BR-19). */
function AdjustmentForm({ voucher }: { voucher: LedgerItem }) {
  const queryClient = useQueryClient()
  const [form] = Form.useForm<{ adjustmentNote: string }>()
  const save = useMutation({
    mutationFn: (note: string) => ledgerApi.updateNote(voucher.voucherCode, note),
    onSuccess: (next) => {
      queryClient.setQueryData(['voucher', voucher.voucherCode], next)
      message.success('Đã lưu')
    },
    onError: (e) => showFormError(form, e),
  })

  return (
    <Form
      form={form}
      className="panel no-print"
      style={{ marginTop: 16 }}
      layout="vertical"
      requiredMark={false}
      initialValues={{ adjustmentNote: voucher.adjustmentNote ?? '' }}
      onFinish={(v) => save.mutate(v.adjustmentNote)}
    >
      <Form.Item
        name="adjustmentNote"
        label="Ghi chú điều chỉnh"
        extra="Số tiền trên phiếu không sửa được. Ghi chú được lưu vào nhật ký hệ thống."
        rules={[
          { required: true, whitespace: true, message: 'Nhập ghi chú điều chỉnh' },
          { max: 500, message: 'Ghi chú tối đa 500 ký tự' },
        ]}
      >
        <Input.TextArea rows={3} />
      </Form.Item>
      <Button htmlType="submit" loading={save.isPending}>
        Lưu ghi chú
      </Button>
    </Form>
  )
}
