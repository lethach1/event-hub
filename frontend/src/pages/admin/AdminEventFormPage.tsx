import {
  Button,
  Card,
  Col,
  DatePicker,
  Divider,
  Form,
  Input,
  InputNumber,
  Modal,
  Row,
  Select,
  Space,
  Switch,
  Tabs,
  Typography,
  Upload,
  message,
} from 'antd'
import {
  CalendarOutlined,
  InfoCircleOutlined,
  SafetyCertificateOutlined,
  TagsOutlined,
} from '@ant-design/icons'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate, useParams } from 'react-router-dom'
import { useEffect, useState } from 'react'
import { adminApi } from '../../api/admin'
import { categoriesApi } from '../../api/categories'
import { PageHeader } from '../../components/PageHeader'
import { EventStatusTag } from '../../components/StatusTag'
import { dayjs, toIso } from '../../utils/datetime'
import { fileUrl } from '../../utils/fileUrl'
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
  const format = Form.useWatch('format', form)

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
        subtitle={
          isNew
            ? 'Điền thông tin theo từng nhóm bên dưới'
            : event
              ? `ID #${event.id}`
              : undefined
        }
        extra={
          <Space wrap>
            {!isNew && event ? <EventStatusTag status={event.status} /> : null}
            {!isNew && event && ['PUBLISHED', 'ONGOING', 'HIDDEN'].includes(event.status) ? (
              <Button danger onClick={() => setCancelOpen(true)}>
                Hủy sự kiện
              </Button>
            ) : null}
            <Button onClick={() => navigate('/quan-tri/su-kien')}>Quay lại</Button>
            <Button type="primary" loading={saveMut.isPending} onClick={() => form.submit()}>
              {isNew ? 'Tạo sự kiện' : 'Lưu thay đổi'}
            </Button>
          </Space>
        }
      />

      <Form
        form={form}
        layout="vertical"
        requiredMark="optional"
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
        <Tabs
          type="card"
          items={[
            {
              key: 'info',
              label: (
                <span>
                  <InfoCircleOutlined /> Thông tin
                </span>
              ),
              children: (
                <Card variant="borderless" styles={{ body: { paddingTop: 8 } }}>
                  <Row gutter={[24, 8]}>
                    <Col xs={24} lg={16}>
                      <Form.Item name="title" label="Tiêu đề" rules={[{ required: true, max: 200 }]}>
                        <Input size="large" placeholder="Ví dụ: Workshop Spring Boot" />
                      </Form.Item>
                      <Form.Item name="description" label="Mô tả">
                        <Input.TextArea rows={6} placeholder="Giới thiệu nội dung sự kiện..." showCount maxLength={5000} />
                      </Form.Item>
                    </Col>
                    <Col xs={24} lg={8}>
                      <Form.Item name="categoryId" label="Danh mục" rules={[{ required: true, message: 'Chọn danh mục' }]}>
                        <Select
                          size="large"
                          placeholder="Chọn danh mục"
                          options={(categories ?? []).map((c) => ({ value: c.id, label: c.name }))}
                        />
                      </Form.Item>
                      <Form.Item name="format" label="Hình thức" rules={[{ required: true }]}>
                        <Select
                          size="large"
                          disabled={locked}
                          options={[
                            { value: 'OFFLINE', label: 'Offline' },
                            { value: 'ONLINE', label: 'Online' },
                          ]}
                        />
                      </Form.Item>
                      {format === 'ONLINE' ? (
                        <Form.Item name="onlineLink" label="Link online">
                          <Input placeholder="https://..." />
                        </Form.Item>
                      ) : (
                        <Form.Item name="location" label="Địa điểm">
                          <Input placeholder="Địa chỉ / hội trường" />
                        </Form.Item>
                      )}
                      {!isNew ? (
                        <>
                          <Divider style={{ margin: '8px 0 16px' }} />
                          <Typography.Text type="secondary" style={{ display: 'block', marginBottom: 8 }}>
                            Ảnh bìa (JPG/PNG ≤ 2MB)
                          </Typography.Text>
                          {event?.coverImage ? (
                            <img
                              src={fileUrl(event.coverImage)}
                              alt="cover"
                              style={{
                                width: '100%',
                                height: 140,
                                objectFit: 'cover',
                                borderRadius: 8,
                                marginBottom: 12,
                              }}
                            />
                          ) : null}
                          <Upload
                            beforeUpload={(file) => {
                              const ok =
                                ['image/jpeg', 'image/png'].includes(file.type) &&
                                file.size <= 2 * 1024 * 1024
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
                            <Button block loading={coverMut.isPending}>
                              Tải ảnh bìa
                            </Button>
                          </Upload>
                        </>
                      ) : (
                        <Typography.Paragraph type="secondary" style={{ marginTop: 8 }}>
                          Lưu sự kiện trước, sau đó tải ảnh bìa khi chỉnh sửa.
                        </Typography.Paragraph>
                      )}
                      {locked ? (
                        <Typography.Text type="warning">
                          Đã có đăng ký — không đổi hình thức / giá vé.
                        </Typography.Text>
                      ) : null}
                    </Col>
                  </Row>
                </Card>
              ),
            },
            {
              key: 'time',
              label: (
                <span>
                  <CalendarOutlined /> Thời gian
                </span>
              ),
              children: (
                <Card variant="borderless" styles={{ body: { paddingTop: 8 } }}>
                  <Typography.Paragraph type="secondary">
                    Thời gian diễn ra và cửa sổ mở/đóng đăng ký.
                  </Typography.Paragraph>
                  <Row gutter={[24, 8]}>
                    <Col xs={24} md={12}>
                      <Form.Item name="startAt" label="Bắt đầu sự kiện" rules={[{ required: true }]}>
                        <DatePicker showTime style={{ width: '100%' }} size="large" />
                      </Form.Item>
                    </Col>
                    <Col xs={24} md={12}>
                      <Form.Item
                        name="endAt"
                        label="Kết thúc sự kiện"
                        rules={[
                          { required: true },
                          ({ getFieldValue }) => ({
                            validator(_, value) {
                              const start = getFieldValue('startAt')
                              if (!value || !start || value.isAfter(start)) return Promise.resolve()
                              return Promise.reject(new Error('Kết thúc phải sau bắt đầu'))
                            },
                          }),
                        ]}
                      >
                        <DatePicker showTime style={{ width: '100%' }} size="large" />
                      </Form.Item>
                    </Col>
                    <Col xs={24} md={12}>
                      <Form.Item name="registerOpenAt" label="Mở đăng ký">
                        <DatePicker showTime style={{ width: '100%' }} size="large" />
                      </Form.Item>
                    </Col>
                    <Col xs={24} md={12}>
                      <Form.Item name="registerCloseAt" label="Đóng đăng ký">
                        <DatePicker showTime style={{ width: '100%' }} size="large" />
                      </Form.Item>
                    </Col>
                  </Row>
                </Card>
              ),
            },
            {
              key: 'ticket',
              label: (
                <span>
                  <TagsOutlined /> Vé & chỗ
                </span>
              ),
              children: (
                <Card variant="borderless" styles={{ body: { paddingTop: 8 } }}>
                  <Row gutter={[24, 8]}>
                    <Col xs={24} md={8}>
                      <Form.Item name="ticketPrice" label="Giá vé (đ)" rules={[{ required: true }]}>
                        <InputNumber
                          min={0}
                          step={1000}
                          style={{ width: '100%' }}
                          size="large"
                          disabled={locked}
                          formatter={(v) => `${v}`.replace(/\B(?=(\d{3})+(?!\d))/g, '.')}
                          parser={(v) => Number((v || '0').replace(/\./g, '')) as 0}
                        />
                      </Form.Item>
                    </Col>
                    <Col xs={24} md={8}>
                      <Form.Item name="capacity" label="Sức chứa" rules={[{ required: true }]}>
                        <InputNumber min={1} style={{ width: '100%' }} size="large" />
                      </Form.Item>
                    </Col>
                    <Col xs={24} md={8}>
                      <Form.Item name="holdHours" label="Giờ giữ chỗ (1–168)">
                        <InputNumber min={1} max={168} style={{ width: '100%' }} size="large" />
                      </Form.Item>
                    </Col>
                  </Row>
                </Card>
              ),
            },
            {
              key: 'policy',
              label: (
                <span>
                  <SafetyCertificateOutlined /> Chính sách
                </span>
              ),
              children: (
                <Card variant="borderless" styles={{ body: { paddingTop: 8 } }}>
                  <Row gutter={[24, 16]}>
                    <Col xs={24} md={12}>
                      <Card size="small" title="Đăng ký & hủy" type="inner">
                        <Form.Item
                          name="waitlistEnabled"
                          label="Bật danh sách chờ khi hết chỗ"
                          valuePropName="checked"
                          style={{ marginBottom: 12 }}
                        >
                          <Switch />
                        </Form.Item>
                        <Form.Item
                          name="selfCancelEnabled"
                          label="Cho phép tự hủy"
                          valuePropName="checked"
                          style={{ marginBottom: 12 }}
                        >
                          <Switch />
                        </Form.Item>
                        <Form.Item name="selfCancelBeforeHours" label="Tự hủy trước (giờ)">
                          <InputNumber min={0} style={{ width: '100%' }} />
                        </Form.Item>
                      </Card>
                    </Col>
                    <Col xs={24} md={12}>
                      <Card size="small" title="Nhắc lịch & check-in" type="inner">
                        <Form.Item
                          name="reminderEnabled"
                          label="Gửi nhắc lịch"
                          valuePropName="checked"
                          style={{ marginBottom: 12 }}
                        >
                          <Switch />
                        </Form.Item>
                        <Form.Item name="reminderHours1" label="Nhắc trước (giờ)">
                          <InputNumber min={1} max={168} style={{ width: '100%' }} />
                        </Form.Item>
                        <Form.Item name="checkinOpenMinutes" label="Mở check-in trước (phút)">
                          <InputNumber min={0} style={{ width: '100%' }} />
                        </Form.Item>
                      </Card>
                    </Col>
                    <Col xs={24} md={12}>
                      <Card size="small" title="Sau sự kiện" type="inner">
                        <Form.Item
                          name="feedbackEnabled"
                          label="Cho phép đánh giá"
                          valuePropName="checked"
                          style={{ marginBottom: 12 }}
                        >
                          <Switch />
                        </Form.Item>
                        <Form.Item
                          name="noshowPenaltyEnabled"
                          label="Phạt no-show"
                          valuePropName="checked"
                          style={{ marginBottom: 0 }}
                        >
                          <Switch />
                        </Form.Item>
                      </Card>
                    </Col>
                  </Row>
                </Card>
              ),
            },
          ]}
        />

        <div
          style={{
            marginTop: 24,
            padding: '16px 0 0',
            borderTop: '1px solid #f0f0f0',
            display: 'flex',
            justifyContent: 'flex-end',
            gap: 8,
          }}
        >
          <Button onClick={() => navigate('/quan-tri/su-kien')}>Hủy</Button>
          <Button type="primary" htmlType="submit" loading={saveMut.isPending} size="large">
            {isNew ? 'Tạo sự kiện' : 'Lưu thay đổi'}
          </Button>
        </div>
      </Form>

      <Modal title="Hủy sự kiện" open={cancelOpen} onCancel={() => setCancelOpen(false)} footer={null}>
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
