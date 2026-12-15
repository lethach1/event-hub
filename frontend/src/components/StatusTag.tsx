import { Tag } from 'antd'
import type { EventStatus, RegistrationStatus } from '../types/enums'

const registrationLabels: Record<RegistrationStatus, { color: string; label: string }> = {
  WAITLISTED: { color: 'default', label: 'Danh sách chờ' },
  PENDING_PAYMENT: { color: 'orange', label: 'Chờ thanh toán' },
  CONFIRMED: { color: 'green', label: 'Đã xác nhận' },
  CHECKED_IN: { color: 'blue', label: 'Đã check-in' },
  NO_SHOW: { color: 'volcano', label: 'Vắng mặt' },
  CANCELLED: { color: 'red', label: 'Đã hủy' },
  EXPIRED: { color: 'default', label: 'Hết hạn' },
  REFUND_PENDING: { color: 'gold', label: 'Chờ hoàn tiền' },
  REFUNDED: { color: 'purple', label: 'Đã hoàn' },
}

const eventLabels: Record<EventStatus, { color: string; label: string }> = {
  DRAFT: { color: 'default', label: 'Nháp' },
  PUBLISHED: { color: 'green', label: 'Đã đăng' },
  HIDDEN: { color: 'default', label: 'Ẩn' },
  ONGOING: { color: 'blue', label: 'Đang diễn ra' },
  COMPLETED: { color: 'cyan', label: 'Kết thúc' },
  CANCELLED: { color: 'red', label: 'Đã hủy' },
}

export function RegistrationStatusTag({ status }: { status: RegistrationStatus }) {
  const meta = registrationLabels[status]
  return <Tag color={meta.color}>{meta.label}</Tag>
}

export function EventStatusTag({ status }: { status: EventStatus }) {
  const meta = eventLabels[status]
  return <Tag color={meta.color}>{meta.label}</Tag>
}
