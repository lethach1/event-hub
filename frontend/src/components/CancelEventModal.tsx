import { Alert, Button, Form, Input, Modal, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { adminApi } from '../api/admin'
import { showFormError } from '../utils/error'
import { MoneyText } from './MoneyText'
import { PageState } from './PageState'

/** Hủy sự kiện: xem số vé và số tiền phải hoàn trước khi xác nhận (UC-18, BR-13). */
export function CancelEventModal({
  event,
  onClose,
}: {
  event: { id: number; title: string }
  onClose: () => void
}) {
  const queryClient = useQueryClient()
  const [form] = Form.useForm<{ reason: string }>()
  const summary = useQuery({
    queryKey: ['event-cancel-summary', event.id],
    queryFn: () => adminApi.events.cancelSummary(event.id),
    gcTime: 0,
  })
  const cancel = useMutation({
    mutationFn: (reason: string) => adminApi.events.cancel(event.id, reason),
    onSuccess: ({ message: text }) => {
      message.success(text ?? 'Đã hủy sự kiện')
      queryClient.invalidateQueries()
      onClose()
    },
    onError: (e) => showFormError(form, e),
  })

  return (
    <Modal title={`Hủy sự kiện "${event.title}"`} open onCancel={onClose} footer={null}>
      <PageState query={summary}>
        {(s) => (
          <>
            <Alert
              type="warning"
              showIcon
              style={{ marginBottom: 16 }}
              title="Không thể hoàn tác sau khi hủy"
              description={
                <>
                  <div>
                    {s.paidTickets} vé đã thu tiền (kể cả vé đã check-in) chuyển sang chờ hoàn, tổng phải hoàn{' '}
                    <strong>
                      <MoneyText value={s.refundTotal} />
                    </strong>{' '}
                    (không áp dụng tiền phạt).
                  </div>
                  <div>{s.otherRegistrations} lượt đăng ký còn lại bị hủy. Tất cả đều nhận email thông báo.</div>
                </>
              }
            />
            <Form form={form} layout="vertical" requiredMark={false} onFinish={(v) => cancel.mutate(v.reason)}>
              <Form.Item
                name="reason"
                label="Lý do hủy"
                extra="Lý do này được gửi cho người đã đăng ký."
                rules={[
                  { required: true, whitespace: true, message: 'Nhập lý do hủy sự kiện' },
                  { min: 5, max: 255, message: 'Lý do hủy từ 5 đến 255 ký tự' },
                ]}
              >
                <Input.TextArea rows={3} />
              </Form.Item>
              <Button danger type="primary" htmlType="submit" loading={cancel.isPending} block>
                {cancel.isPending ? 'Đang xử lý…' : 'Xác nhận hủy sự kiện'}
              </Button>
            </Form>
          </>
        )}
      </PageState>
    </Modal>
  )
}
