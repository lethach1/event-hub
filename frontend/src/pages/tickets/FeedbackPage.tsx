import { Button, Card, Form, Input, Rate, message } from 'antd'
import { useMutation } from '@tanstack/react-query'
import { useNavigate, useParams } from 'react-router-dom'
import { registrationsApi } from '../../api/registrations'
import { PageHeader } from '../../components/PageHeader'
import { showApiError } from '../../utils/error'

export function FeedbackPage() {
  const { code = '' } = useParams()
  const navigate = useNavigate()

  const mut = useMutation({
    mutationFn: (values: { rating: number; comment?: string }) =>
      registrationsApi.feedback(code, values),
    onSuccess: () => {
      message.success('Cảm ơn bạn đã đánh giá')
      navigate(`/ve-cua-toi/${code}`)
    },
    onError: showApiError,
  })

  return (
    <div>
      <PageHeader title="Đánh giá sự kiện" />
      <Card style={{ maxWidth: 520 }}>
        <Form layout="vertical" onFinish={(v) => mut.mutate(v)}>
          <Form.Item name="rating" label="Mức độ hài lòng" rules={[{ required: true }]}>
            <Rate />
          </Form.Item>
          <Form.Item name="comment" label="Nhận xét" rules={[{ max: 500 }]}>
            <Input.TextArea rows={4} maxLength={500} showCount />
          </Form.Item>
          <Button type="primary" htmlType="submit" loading={mut.isPending}>
            Gửi đánh giá
          </Button>
        </Form>
      </Card>
    </div>
  )
}
