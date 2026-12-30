import {
  Alert,
  Button,
  Col,
  DatePicker,
  Form,
  Input,
  InputNumber,
  Radio,
  Row,
  Select,
  Space,
  Switch,
  Upload,
  message,
} from 'antd'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState, type ReactNode } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { adminApi } from '../../api/admin'
import { categoriesApi } from '../../api/categories'
import { CancelEventModal } from '../../components/CancelEventModal'
import { EventCover } from '../../components/EventCover'
import { NotFoundPage } from '../../components/NotFoundPage'
import { PageHeader } from '../../components/PageHeader'
import { PageState } from '../../components/PageState'
import { EventStatusTag } from '../../components/StatusTag'
import type { EventDetail, EventFormPayload } from '../../types/event'
import { toIso, toPicker, type dayjs } from '../../utils/datetime'
import { showApiError, showFormError } from '../../utils/error'
import { formatLabels, toOptions } from '../../utils/labels'
import { moneyInputProps } from '../../utils/moneyInput'

const COVER_MESSAGE = 'Ảnh bìa là JPG hoặc PNG, dưới 2 MB'
const NOT_FOUND = 'Không tìm thấy sự kiện này.'

type TimeField = 'startAt' | 'endAt' | 'registerOpenAt' | 'registerCloseAt'
type FormValues = Omit<EventFormPayload, TimeField> & Record<TimeField, dayjs.Dayjs | null | undefined>

const defaults: Partial<FormValues> = {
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
}

export function AdminEventFormPage() {
  const { id } = useParams()
  if (id === 'new') return <EventForm key="new" />
  const eventId = Number(id)
  if (!Number.isInteger(eventId) || eventId <= 0) return <NotFoundPage message={NOT_FOUND} />
  return <EditEvent key={eventId} eventId={eventId} />
}

/** Tách khỏi cache của các trang khác và không giữ lại: form phải mở từ bản mới nhất, nếu không sẽ lưu đè bản cũ. */
const formQuery = (eventId: number) => ({
  queryKey: ['admin-event-form', eventId],
  queryFn: () => adminApi.events.detail(eventId),
})

function EditEvent({ eventId }: { eventId: number }) {
  const query = useQuery({ ...formQuery(eventId), gcTime: 0 })
  return (
    <PageState query={query} notFound={NOT_FOUND}>
      {(event) => <EventForm event={event} />}
    </PageState>
  )
}

function toFormValues(event: EventDetail): Partial<FormValues> {
  return {
    title: event.title,
    description: event.description ?? undefined,
    categoryId: event.categoryId,
    format: event.format,
    location: event.location ?? undefined,
    onlineLink: event.onlineLink ?? undefined,
    startAt: toPicker(event.startAt),
    endAt: toPicker(event.endAt),
    registerOpenAt: toPicker(event.registerOpenAt),
    registerCloseAt: toPicker(event.registerCloseAt),
    ticketPrice: event.ticketPrice,
    capacity: event.capacity,
    holdHours: event.holdHours,
    waitlistEnabled: event.waitlistEnabled,
    reminderEnabled: event.reminderEnabled,
    reminderHours1: event.reminderHours1,
    reminderHours2: event.reminderHours2,
    selfCancelEnabled: event.selfCancelEnabled,
    selfCancelBeforeHours: event.selfCancelBeforeHours,
    checkinOpenMinutes: event.checkinOpenMinutes,
    feedbackEnabled: event.feedbackEnabled,
    noshowPenaltyEnabled: event.noshowPenaltyEnabled,
  }
}

/** Hạn đăng ký đang theo mặc định "bằng giờ bắt đầu" và chưa bị sửa: để server tự dời theo giờ bắt đầu mới. */
function followsStart(event: EventDetail | undefined, registerCloseAt: dayjs.Dayjs | null | undefined): boolean {
  return Boolean(
    event?.registerCloseAt &&
      event.registerCloseAt === event.startAt &&
      registerCloseAt?.isSame(toPicker(event.registerCloseAt), 'minute'),
  )
}

function toPayload(values: FormValues, event?: EventDetail): EventFormPayload {
  return {
    ...values,
    startAt: toIso(values.startAt)!,
    endAt: toIso(values.endAt)!,
    registerOpenAt: toIso(values.registerOpenAt) ?? null,
    registerCloseAt: followsStart(event, values.registerCloseAt) ? undefined : (toIso(values.registerCloseAt) ?? null),
    reminderHours2: values.reminderHours2 ?? null,
  }
}

function EventForm({ event }: { event?: EventDetail }) {
  const [form] = Form.useForm<FormValues>()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [cancelOpen, setCancelOpen] = useState(false)
  const format = Form.useWatch('format', form) ?? event?.format ?? 'OFFLINE'
  const reminderEnabled = Form.useWatch('reminderEnabled', form)
  const selfCancelEnabled = Form.useWatch('selfCancelEnabled', form)
  const price = Form.useWatch('ticketPrice', form) ?? 0

  const closed = event?.status === 'COMPLETED' || event?.status === 'CANCELLED'
  const locked = event?.hasRegistrations ?? false

  const { data: categories } = useQuery({ queryKey: ['categories'], queryFn: categoriesApi.list })
  const categoryOptions = (categories ?? []).map((c) => ({ value: c.id, label: c.name }))
  // Danh mục đã bị ẩn không chọn được cho sự kiện mới, nhưng sự kiện đang dùng vẫn phải hiện đúng tên.
  if (event?.categoryId && categories && !categories.some((c) => c.id === event.categoryId)) {
    categoryOptions.push({ value: event.categoryId, label: `${event.categoryName} (đang ẩn)` })
  }

  const save = useMutation({
    mutationFn: (values: FormValues) =>
      event ? adminApi.events.update(event.id, toPayload(values, event)) : adminApi.events.create(toPayload(values)),
    onSuccess: (saved) => {
      message.success('Đã lưu')
      queryClient.setQueryData(['admin-event-form', saved.id], saved)
      queryClient.invalidateQueries({ queryKey: ['admin-events'] })
      queryClient.invalidateQueries({ queryKey: ['admin-event', saved.id] })
      queryClient.invalidateQueries({ queryKey: ['event', saved.id] })
      if (event) form.setFieldsValue(toFormValues(saved))
      else navigate(`/admin/events/${saved.id}`, { replace: true })
    },
    onError: (e) => showFormError(form, e),
  })
  const publish = useMutation({
    mutationFn: async () => {
      // Lưu những gì đang có trên form trước, để bản được đăng đúng là bản đang nhìn thấy.
      const values = await form.validateFields()
      await adminApi.events.update(event!.id, toPayload(values, event))
      return adminApi.events.publish(event!.id)
    },
    onSuccess: (saved) => {
      message.success('Đã đăng sự kiện')
      queryClient.setQueryData(['admin-event-form', saved.id], saved)
      queryClient.invalidateQueries({ queryKey: ['admin-events'] })
      queryClient.invalidateQueries({ queryKey: ['admin-event', saved.id] })
      form.setFieldsValue(toFormValues(saved))
    },
    onError: (e) => {
      if ('errorFields' in e) message.error('Còn trường chưa hợp lệ, xem các ô viền đỏ')
      else showFormError(form, e)
    },
  })

  return (
    <div style={{ maxWidth: 960 }}>
      <PageHeader
        title={event ? event.title : 'Tạo sự kiện'}
        subtitle={event ? undefined : 'Sự kiện được lưu ở trạng thái Nháp, chỉ hiện công khai sau khi đăng.'}
        extra={
          <Space wrap>
            {event ? <EventStatusTag status={event.status} /> : null}
            {event ? (
              <Link to={`/admin/events/${event.id}/registrations`}>
                <Button>Người đăng ký</Button>
              </Link>
            ) : null}
            {event && ['DRAFT', 'PUBLISHED', 'HIDDEN'].includes(event.status) ? (
              <Button danger onClick={() => setCancelOpen(true)}>
                Hủy sự kiện
              </Button>
            ) : null}
          </Space>
        }
      />
      {closed ? (
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          title={event?.status === 'CANCELLED' ? 'Sự kiện đã hủy, chỉ xem' : 'Sự kiện đã kết thúc, chỉ xem'}
          description={event?.cancelReason ? `Lý do hủy: ${event.cancelReason}` : undefined}
        />
      ) : locked ? (
        <Alert
          type="info"
          showIcon
          style={{ marginBottom: 16 }}
          title="Đã có người đăng ký nên giá vé và hình thức bị khóa"
          description="Đổi thời gian hoặc địa điểm thì hệ thống gửi email báo cho người đã đăng ký."
        />
      ) : null}

      <Form<FormValues>
        form={form}
        layout="vertical"
        disabled={closed}
        initialValues={event ? toFormValues(event) : defaults}
        scrollToFirstError={{ block: 'center' }}
        onFinish={(v) => save.mutate(v)}
      >
        <Section title="Thông tin">
          <Form.Item
            name="title"
            label="Tiêu đề"
            rules={[
              { required: true, whitespace: true, message: 'Tiêu đề từ 5 đến 200 ký tự' },
              { min: 5, max: 200, message: 'Tiêu đề từ 5 đến 200 ký tự' },
            ]}
          >
            <Input />
          </Form.Item>
          <Form.Item name="description" label="Mô tả">
            <Input.TextArea autoSize={{ minRows: 5, maxRows: 16 }} />
          </Form.Item>
          <Row gutter={24}>
            <Col xs={24} md={12}>
              <Form.Item name="categoryId" label="Danh mục" rules={[{ required: true, message: 'Chọn danh mục' }]}>
                <Select placeholder="Chọn danh mục" options={categoryOptions} />
              </Form.Item>
            </Col>
            <Col xs={24} md={12}>
              <Form.Item name="format" label="Hình thức">
                <Radio.Group disabled={locked || closed} options={toOptions(formatLabels)} />
              </Form.Item>
            </Col>
          </Row>
          {format === 'ONLINE' ? (
            <Form.Item
              name="onlineLink"
              label="Link online"
              rules={[
                { required: true, message: 'Nhập link hợp lệ cho sự kiện online' },
                { pattern: /^https?:\/\/[^\s/$.?#]\S*$/, message: 'Nhập link hợp lệ cho sự kiện online' },
                { max: 255, message: 'Link tối đa 255 ký tự' },
              ]}
            >
              <Input type="url" placeholder="https://" />
            </Form.Item>
          ) : (
            <Form.Item
              name="location"
              label="Địa điểm"
              rules={[
                { required: true, whitespace: true, message: 'Nhập địa điểm cho sự kiện offline' },
                { max: 255, message: 'Địa điểm tối đa 255 ký tự' },
              ]}
            >
              <Input />
            </Form.Item>
          )}
          {event ? (
            <CoverField event={event} />
          ) : (
            <span className="muted">Ảnh bìa được tải lên sau khi lưu sự kiện lần đầu.</span>
          )}
        </Section>

        <Section title="Thời gian">
          <Row gutter={24}>
            <TimeItem name="startAt" label="Bắt đầu" rules={[{ required: true, message: 'Chọn giờ bắt đầu' }]} />
            <TimeItem
              name="endAt"
              label="Kết thúc"
              dependencies={['startAt']}
              rules={[
                { required: true, message: 'Chọn giờ kết thúc' },
                ({ getFieldValue }) => ({
                  validator: (_, value) => {
                    const start = getFieldValue('startAt')
                    return !value || !start || value.isAfter(start)
                      ? Promise.resolve()
                      : Promise.reject(new Error('Giờ kết thúc phải sau giờ bắt đầu'))
                  },
                }),
              ]}
            />
            <TimeItem name="registerOpenAt" label="Mở đăng ký" extra="Để trống: mở ngay khi đăng sự kiện" />
            <TimeItem
              name="registerCloseAt"
              label="Đóng đăng ký"
              extra="Để trống: đóng khi sự kiện bắt đầu"
              dependencies={['startAt', 'registerOpenAt']}
              rules={[
                ({ getFieldValue }) => ({
                  validator: (_, value) => {
                    const start = getFieldValue('startAt')
                    const open = getFieldValue('registerOpenAt')
                    if (value && start && !followsStart(event, value) && value.isAfter(start)) {
                      return Promise.reject(new Error('Hạn đăng ký không được sau giờ bắt đầu'))
                    }
                    if (value && open && !value.isAfter(open)) {
                      return Promise.reject(new Error('Giờ đóng đăng ký phải sau giờ mở đăng ký'))
                    }
                    return Promise.resolve()
                  },
                }),
              ]}
            />
          </Row>
        </Section>

        <Section title="Vé và chỗ">
          <Row gutter={24}>
            <Col xs={24} md={8}>
              <Form.Item
                name="ticketPrice"
                label="Giá vé"
                extra="0đ là sự kiện miễn phí"
                rules={[
                  { required: true, message: 'Nhập giá vé' },
                  { type: 'integer', min: 0, message: 'Giá vé không được âm' },
                ]}
              >
                <InputNumber<number> {...moneyInputProps} disabled={locked || closed} style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col xs={24} md={8}>
              <Form.Item
                name="capacity"
                label="Sức chứa"
                extra={event?.seatsUsed ? `Đang dùng ${event.seatsUsed} chỗ` : undefined}
                rules={[
                  { required: true, message: 'Nhập sức chứa' },
                  { type: 'integer', min: 1, message: 'Sức chứa phải lớn hơn 0' },
                  {
                    type: 'integer',
                    min: event?.seatsUsed ?? 0,
                    message: `Sức chứa không được nhỏ hơn số chỗ đã đăng ký là ${event?.seatsUsed ?? 0}`,
                  },
                ]}
              >
                <InputNumber style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col xs={24} md={8}>
              <HoursItem
                name="holdHours"
                label="Thời gian giữ chỗ"
                extra="Chỉ áp dụng sự kiện có phí"
                message="Thời gian giữ chỗ từ 1 đến 168 giờ"
              />
            </Col>
          </Row>
          <SwitchItem name="waitlistEnabled" label="Bật danh sách chờ khi hết chỗ" />
        </Section>

        <Section title="Chính sách">
          <Row gutter={24}>
            <Col xs={24} md={12}>
              <SwitchItem name="selfCancelEnabled" label="Cho phép người tham gia tự hủy" />
              <Form.Item
                name="selfCancelBeforeHours"
                label="Hạn chót tự hủy"
                extra="Số giờ trước giờ bắt đầu; 0 là hủy được đến lúc bắt đầu"
                rules={[
                  { required: true, message: 'Nhập hạn chót tự hủy' },
                  { type: 'integer', min: 0, message: 'Hạn chót tự hủy không được âm' },
                ]}
              >
                <InputNumber suffix="giờ" disabled={closed || !selfCancelEnabled} style={{ width: '100%' }} />
              </Form.Item>
              <Form.Item
                name="checkinOpenMinutes"
                label="Mở check-in trước giờ bắt đầu"
                rules={[
                  { required: true, message: 'Nhập số phút mở check-in' },
                  { type: 'integer', min: 0, message: 'Số phút mở check-in không được âm' },
                ]}
              >
                <InputNumber suffix="phút" style={{ width: '100%' }} />
              </Form.Item>
            </Col>
            <Col xs={24} md={12}>
              <SwitchItem name="reminderEnabled" label="Gửi email nhắc lịch" />
              <HoursItem
                name="reminderHours1"
                label="Nhắc trước"
                message="Mốc nhắc từ 1 đến 168 giờ"
                disabled={closed || !reminderEnabled}
              />
              <HoursItem
                name="reminderHours2"
                label="Mốc nhắc thứ hai (không bắt buộc)"
                message="Mốc nhắc từ 1 đến 168 giờ"
                optional
                disabled={closed || !reminderEnabled}
              />
            </Col>
          </Row>
          <SwitchItem name="feedbackEnabled" label="Mở đánh giá trong 7 ngày sau khi kết thúc" />
          <SwitchItem
            name="noshowPenaltyEnabled"
            label={
              price > 0 ? 'Trừ điểm uy tín khi vắng mặt (chỉ có tác dụng với sự kiện miễn phí)' : 'Trừ điểm uy tín khi vắng mặt'
            }
          />
        </Section>

        {closed ? null : (
          <Space wrap>
            <Button type="primary" size="large" htmlType="submit" loading={save.isPending}>
              {event ? 'Lưu thay đổi' : 'Lưu nháp'}
            </Button>
            {event?.status === 'DRAFT' ? (
              <Button size="large" loading={publish.isPending} onClick={() => publish.mutate()}>
                Lưu và đăng
              </Button>
            ) : null}
            <Link to="/admin/events">
              <Button size="large" type="text">
                Về danh sách
              </Button>
            </Link>
          </Space>
        )}
      </Form>
      {event && cancelOpen ? <CancelEventModal event={event} onClose={() => setCancelOpen(false)} /> : null}
    </div>
  )
}

function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section className="panel" style={{ marginBottom: 16 }}>
      <h2 className="section-title">{title}</h2>
      {children}
    </section>
  )
}

function TimeItem({ name, ...item }: { name: TimeField } & Omit<React.ComponentProps<typeof Form.Item>, 'children' | 'name'>) {
  return (
    <Col xs={24} md={12}>
      <Form.Item name={name} {...item}>
        <DatePicker showTime={{ format: 'HH:mm' }} format="DD/MM/YYYY HH:mm" style={{ width: '100%' }} />
      </Form.Item>
    </Col>
  )
}

function SwitchItem({ name, label }: { name: keyof FormValues; label: string }) {
  return (
    <Form.Item name={name} label={label} layout="horizontal" valuePropName="checked" colon={false}>
      <Switch />
    </Form.Item>
  )
}

function HoursItem({
  name,
  label,
  message: text,
  extra,
  optional = false,
  disabled,
}: {
  name: 'holdHours' | 'reminderHours1' | 'reminderHours2'
  label: string
  message: string
  extra?: string
  optional?: boolean
  disabled?: boolean
}) {
  return (
    <Form.Item
      name={name}
      label={label}
      extra={extra}
      rules={[
        { required: !optional, message: text },
        { type: 'integer', min: 1, max: 168, message: text },
      ]}
    >
      <InputNumber suffix="giờ" disabled={disabled} style={{ width: '100%' }} />
    </Form.Item>
  )
}

function CoverField({ event }: { event: EventDetail }) {
  const queryClient = useQueryClient()
  const upload = useMutation({
    mutationFn: (file: File) => adminApi.events.cover(event.id, file),
    onSuccess: (saved) => {
      message.success('Đã lưu')
      // Chỉ thay ảnh: các ô đang nhập dở trên form được giữ nguyên.
      queryClient.setQueryData(['admin-event-form', event.id], saved)
      queryClient.invalidateQueries({ queryKey: ['event', event.id] })
    },
    onError: showApiError,
  })

  return (
    <Form.Item label="Ảnh bìa" extra={COVER_MESSAGE}>
      <div className="cover" style={{ maxWidth: 320, marginBottom: 12, overflow: 'hidden', borderRadius: 6 }}>
        <EventCover event={event} />
      </div>
      <Upload
        accept="image/jpeg,image/png"
        showUploadList={false}
        beforeUpload={(file) => {
          if (['image/jpeg', 'image/png'].includes(file.type) && file.size < 2 * 1024 * 1024) upload.mutate(file)
          else message.error(COVER_MESSAGE)
          return false
        }}
      >
        <Button loading={upload.isPending}>{event.coverImage ? 'Đổi ảnh' : 'Tải ảnh lên'}</Button>
      </Upload>
    </Form.Item>
  )
}
