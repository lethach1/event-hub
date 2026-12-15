import {
  Button,
  Collapse,
  DatePicker,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Switch,
  Upload,
  message,
} from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate, useParams } from 'react-router-dom'
import { useEffect, useState } from 'react'
import { adminApi } from '../../api/admin'
import { categoriesApi } from '../../api/categories'
import { PageHeader } from '../../components/PageHeader'
import { dayjs, toIso } from '../../utils/datetime'
import { showApiError } from '../../utils/error'
import type { EventFormPayload } from '../../types/event'

export function AdminEventFormPage() {
  const { id } = useParams()
  const isNew = id === 'new'
  const eventId = isNew ? null : Number(id)
  const [form] = Form.useForm()
  const navigate = useNavigate()
  const qc = useQueryClient()
  const [cancelOpen, setCancelOpen] = useState(false)

  const { data: categories } = useQuery({ queryKey: ['categories'], queryFn: categoriesApi.list })
  const { data: event } = useQuery({
    queryKey: ['admin-event', eventId],
    queryFn: () => adminApi.events.detail(eventId!),
    enabled: eventId != null && Number.isFinite(eventId),
  })

  const locked = (event?.seatsUsed ?? 0) > 0

  useEffect(() => {
    if (!event) return
    form.setFieldsValue({
      ...event,
      startAt: dayjs(event.startAt),
      endAt: dayjs(event.endAt),
      registerOpenAt: event.registerOpenAt ? dayjs(event.registerOpenAt) : undefined,
      registerCloseAt: event.registerCloseAt ? dayjs(event.registerCloseAt) : undefined,
    })
  }, [event, form])

  const saveMut = useMutation({
    mutationFn: async (values: Record<string, unknown>) => {
      const payload: EventFormPayload = {
        title: values.title as string,
        description: values.description as string | undefined,
        categoryId: values.categoryId as number,
        format: values.format as EventFormPayload['format'],
        location: values.location as string | undefined,
        onlineLink: values.onlineLink as string | undefined,
        startAt: toIso(values.startAt as dayjs.Dayjs)!,
        endAt: toIso(values.endAt as dayjs.Dayjs)!,
        registerOpenAt: toIso(values.registerOpenAt as dayjs.Dayjs | undefined),
        registerCloseAt: toIso(values.registerCloseAt as dayjs.Dayjs | undefined),
        ticketPrice: Number(values.ticketPrice ?? 0),
        capacity: Number(values.capacity),
        holdHours: Number(values.holdHours ?? 48),
        waitlistEnabled: Boolean(values.waitlistEnabled),
        reminderEnabled: Boolean(values.reminderEnabled),
        reminderHours1: Number(values.reminderHours1 ?? 24),
        reminderHours2: values.reminderHours2 != null ? Number(values.reminderHours2) : null,
        selfCancelEnabled: Boolean(values.selfCancelEnabled),
        selfCancelBeforeHours: Number(values.selfCancelBeforeHours ?? 0),
        checkinOpenMinutes: Number(values.checkinOpenMinutes ?? 60),
        feedbackEnabled: Boolean(values.feedbackEnabled),
        noshowPenaltyEnabled: Boolean(values.noshowPenaltyEnabled),
      }
      if (isNew) return adminApi.events.create(payload)
      return adminApi.events.update(eventId!, payload)
    },
    onSuccess: (res) => {
      message.success('Đã lưu sự kiện')
      qc.invalidateQueries({ queryKey: ['admin-events'] })
      navigate(`/quan-tri/su-kien/${res.id}`)
    },
    onError: showApiError,
  })

  const cancelMut = useMutation({
    mutationFn: (reason: string) => adminApi.events.cancel(eventId!, reason),
    onSuccess: () => {
      message.success('Đã hủy sự kiện')
      setCancelOpen(false)
      qc.invalidateQueries({ queryKey: ['admin-event', eventId] })
    },
    onError: showApiError,
  })

  const coverMut = useMutation({
    mutationFn: (file: File) => adminApi.events.cover(eventId!, file),
    onSuccess: () => {
      message.success('Đã cập nhật ảnh bìa')
      qc.invalidateQueries({ queryKey: ['admin-event', eventId] })
    },
    onError: showApiError,
  })

  return (
    <div>
      <PageHeader
        title={isNew ? 'Tạo sự kiện' : 'Sửa sự kiện'}
        extra={
          !isNew && event && ['PUBLISHED', 'ONGOING', 'HIDDEN'].includes(event.status) ? (
            <Button danger onClick={() => setCancelOpen(true)}>
              Hủy sự kiện
            </Button>
          ) : null
        }
      />
      <Form
        form={form}
        layout="vertical"
        initialValues={{
          format: 'OFFLINE',
          ticketPrice: 0,
          holdHours: 48,
          waitlistEnabled: true,
          reminderEnabled: true,
          reminderHours1: 24,
          selfCancelEnabled: true,
          selfCancelBeforeHours: 0,
          checkinOpenMinutes: 60,
          feedbackEnabled: true,
          noshowPenaltyEnabled: true,
        }}
        onFinish={(v) => saveMut.mutate(v)}
      >
        <Collapse
          defaultActiveKey={['info', 'time', 'ticket', 'policy']}
          items={[
            {
              key: 'info',
              label: 'Thông tin',
              children: (
                <>
                  <Form.Item name="title" label="Tiêu đề" rules={[{ required: true, max: 200 }]}>
                    <Input />
                  </Form.Item>
                  <Form.Item name="description" label="Mô tả">
                    <Input.TextArea rows={4} />
                  </Form.Item>
                  <Form.Item name="categoryId" label="Danh mục" rules={[{ required: true }]}>
                    <Select options={(categories ?? []).map((c) => ({ value: c.id, label: c.name }))} />
                  </Form.Item>
                  <Form.Item name="format" label="Hình thức" rules={[{ required: true }]}>
                    <Select disabled={locked} options={[{ value: 'OFFLINE', label: 'Offline' }, { value: 'ONLINE', label: 'Online' }]} />
                  </Form.Item>
                  <Form.Item name="location" label="Địa điểm">
                    <Input />
                  </Form.Item>
                  <Form.Item name="onlineLink" label="Link online">
                    <Input />
                  </Form.Item>
                  {!isNew ? (
                    <Upload
                      beforeUpload={(file) => {
                        const ok = ['image/jpeg', 'image/png'].includes(file.type) && file.size <= 2 * 1024 * 1024
                        if (!ok) {
                          message.error('Ảnh JPG/PNG ≤ 2MB')
                          return Upload.LIST_IGNORE
                        }
                        coverMut.mutate(file)
                        return false
                      }}
                      showUploadList={false}
                      maxCount={1}
                    >
                      <Button loading={coverMut.isPending}>Tải ảnh bìa</Button>
                    </Upload>
                  ) : null}
                </>
              ),
            },
            {
              key: 'time',
              label: 'Thời gian',
              children: (
                <>
                  <Form.Item name="startAt" label="Bắt đầu" rules={[{ required: true }]}>
                    <DatePicker showTime style={{ width: '100%' }} />
                  </Form.Item>
                  <Form.Item
                    name="endAt"
                    label="Kết thúc"
                    rules={[
                      { required: true },
                      ({ getFieldValue }) => ({
                        validator(_, value) {
                          const start = getFieldValue('startAt')
                          if (!value || !start || value.isAfter(start)) return Promise.resolve()
                          return Promise.reject(new Error('end > start'))
                        },
                      }),
                    ]}
                  >
                    <DatePicker showTime style={{ width: '100%' }} />
                  </Form.Item>
                  <Form.Item name="registerOpenAt" label="Mở đăng ký">
                    <DatePicker showTime style={{ width: '100%' }} />
                  </Form.Item>
                  <Form.Item name="registerCloseAt" label="Đóng đăng ký">
                    <DatePicker showTime style={{ width: '100%' }} />
                  </Form.Item>
                </>
              ),
            },
            {
              key: 'ticket',
              label: 'Vé & chỗ',
              children: (
                <>
                  <Form.Item name="ticketPrice" label="Giá vé" rules={[{ required: true }]}>
                    <InputNumber min={0} style={{ width: '100%' }} disabled={locked} />
                  </Form.Item>
                  <Form.Item name="capacity" label="Sức chứa" rules={[{ required: true }]}>
                    <InputNumber min={1} style={{ width: '100%' }} />
                  </Form.Item>
                  <Form.Item name="holdHours" label="Giờ giữ chỗ (1–168)">
                    <InputNumber min={1} max={168} style={{ width: '100%' }} />
                  </Form.Item>
                </>
              ),
            },
            {
              key: 'policy',
              label: 'Chính sách',
              children: (
                <>
                  <Form.Item name="waitlistEnabled" label="Waitlist" valuePropName="checked">
                    <Switch />
                  </Form.Item>
                  <Form.Item name="reminderEnabled" label="Nhắc lịch" valuePropName="checked">
                    <Switch />
                  </Form.Item>
                  <Form.Item name="reminderHours1" label="Nhắc trước (giờ)">
                    <InputNumber min={1} max={168} style={{ width: '100%' }} />
                  </Form.Item>
                  <Form.Item name="selfCancelEnabled" label="Tự hủy" valuePropName="checked">
                    <Switch />
                  </Form.Item>
                  <Form.Item name="selfCancelBeforeHours" label="Tự hủy trước (giờ)">
                    <InputNumber min={0} style={{ width: '100%' }} />
                  </Form.Item>
                  <Form.Item name="checkinOpenMinutes" label="Mở check-in trước (phút)">
                    <InputNumber min={0} style={{ width: '100%' }} />
                  </Form.Item>
                  <Form.Item name="feedbackEnabled" label="Cho đánh giá" valuePropName="checked">
                    <Switch />
                  </Form.Item>
                  <Form.Item name="noshowPenaltyEnabled" label="Phạt no-show" valuePropName="checked">
                    <Switch />
                  </Form.Item>
                </>
              ),
            },
          ]}
        />
        <Space style={{ marginTop: 16 }}>
          <Button type="primary" htmlType="submit" loading={saveMut.isPending}>
            Lưu
          </Button>
        </Space>
      </Form>

      <Modal
        title="Hủy sự kiện"
        open={cancelOpen}
        onCancel={() => setCancelOpen(false)}
        footer={null}
      >
        <Form layout="vertical" onFinish={(v) => cancelMut.mutate(v.reason)}>
          <Form.Item name="reason" label="Lý do" rules={[{ required: true, min: 5 }]}>
            <Input.TextArea rows={3} />
          </Form.Item>
          <Button danger type="primary" htmlType="submit" loading={cancelMut.isPending} block>
            Xác nhận hủy (sẽ hoàn tiền theo policy BE)
          </Button>
        </Form>
      </Modal>
    </div>
  )
}
