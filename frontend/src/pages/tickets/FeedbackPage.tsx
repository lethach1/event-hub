import { Alert, Button, Form, Input, Rate, message } from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { registrationsApi } from '../../api/registrations'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import type { FeedbackPayload } from '../../types/registration'
import { showFormError } from '../../utils/error'

export function FeedbackPage() {
  const { code = '' } = useParams()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [form] = Form.useForm<FeedbackPayload>()
  const query = useQuery({ queryKey: ['my-registration', code], queryFn: () => registrationsApi.myDetail(code) })

  const send = useMutation({
    mutationFn: (values: FeedbackPayload) => registrationsApi.feedback(code, values),
    onSuccess: () => {
      message.success('Cảm ơn bạn đã đánh giá')
      queryClient.invalidateQueries({ queryKey: ['my-registration', code] })
      queryClient.invalidateQueries({ queryKey: ['my-registrations'] })
      navigate(`/my-tickets/${code}`, { replace: true })
    },
    onError: (e) => showFormError(form, e),
  })

  return (
    <div style={{ maxWidth: 560 }}>
      <PageState query={query} notFound="Không tìm thấy vé này trong tài khoản của bạn.">
        {(ticket) => (
          <>
            <PageHeader title="Đánh giá sự kiện" subtitle={ticket.eventTitle} />
            {ticket.canFeedback ? (
              <Form
                form={form}
                className="panel"
                layout="vertical"
                requiredMark={false}
                onFinish={(v) => send.mutate(v)}
              >
                <Form.Item
                  name="rating"
                  label="Số sao"
                  rules={[{ required: true, type: 'number', min: 1, max: 5, message: 'Chọn số sao từ 1 đến 5' }]}
                >
                  <Rate style={{ fontSize: 32 }} />
                </Form.Item>
                <Form.Item
                  name="comment"
                  label="Nhận xét (không bắt buộc)"
                  rules={[{ max: 500, message: 'Nhận xét tối đa 500 ký tự' }]}
                >
                  <Input.TextArea rows={4} maxLength={500} showCount />
                </Form.Item>
                <Button type="primary" htmlType="submit" loading={send.isPending}>
                  Gửi đánh giá
                </Button>
              </Form>
            ) : (
              <Alert
                type="info"
                showIcon
                title={ticket.feedbackRating ? 'Bạn đã đánh giá sự kiện này' : 'Chưa thể đánh giá vé này'}
                description={
                  <>
                    Đánh giá mở cho vé đã check-in, trong 7 ngày sau khi sự kiện kết thúc.{' '}
                    <Link to={`/my-tickets/${ticket.code}`}>Xem vé</Link>
                  </>
                }
              />
            )}
          </>
        )}
      </PageState>
    </div>
  )
}
