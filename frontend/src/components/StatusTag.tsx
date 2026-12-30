import { Tag } from 'antd'
import type { EventStatus, RegistrationStatus } from '../types/enums'
import { eventStatusLabels, registrationStatusLabels } from '../utils/labels'

const registrationColors: Record<RegistrationStatus, string> = {
  WAITLISTED: 'default',
  PENDING_PAYMENT: 'warning',
  CONFIRMED: 'success',
  CHECKED_IN: 'success',
  NO_SHOW: 'error',
  CANCELLED: 'default',
  EXPIRED: 'default',
  REFUND_PENDING: 'warning',
  REFUNDED: 'default',
}

const eventColors: Record<EventStatus, string> = {
  DRAFT: 'default',
  PUBLISHED: 'success',
  HIDDEN: 'default',
  ONGOING: 'warning',
  COMPLETED: 'default',
  CANCELLED: 'error',
}

export function RegistrationStatusTag({ status }: { status: RegistrationStatus }) {
  return <Tag color={registrationColors[status]}>{registrationStatusLabels[status]}</Tag>
}

export function EventStatusTag({ status }: { status: EventStatus }) {
  return <Tag color={eventColors[status]}>{eventStatusLabels[status]}</Tag>
}
