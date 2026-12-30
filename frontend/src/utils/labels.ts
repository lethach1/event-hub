import type { EventFormat, EventStatus, PaymentMethod, RegistrationStatus, UserRole } from '../types/enums'

export const roleLabels: Record<UserRole, string> = {
  ATTENDEE: 'Người tham gia',
  CASHIER: 'Thu ngân',
  CHECKIN: 'Nhân viên check-in',
  ADMIN: 'Quản trị',
}

export const formatLabels: Record<EventFormat, string> = {
  OFFLINE: 'Offline',
  ONLINE: 'Online',
}

export const paymentMethodLabels: Record<PaymentMethod, string> = {
  CASH: 'Tiền mặt',
  TRANSFER: 'Chuyển khoản',
}

export const voucherTypeLabels: Record<'PT' | 'PC', string> = {
  PT: 'Phiếu thu',
  PC: 'Phiếu chi',
}

export const registrationStatusLabels: Record<RegistrationStatus, string> = {
  PENDING_PAYMENT: 'Chờ thanh toán',
  CONFIRMED: 'Hợp lệ',
  CHECKED_IN: 'Đã check-in',
  WAITLISTED: 'Danh sách chờ',
  NO_SHOW: 'Vắng mặt',
  CANCELLED: 'Đã hủy',
  EXPIRED: 'Hết hạn',
  REFUND_PENDING: 'Chờ hoàn tiền',
  REFUNDED: 'Đã hoàn tiền',
}

export const registrationStatuses = Object.keys(registrationStatusLabels) as RegistrationStatus[]

export const eventStatusLabels: Record<EventStatus, string> = {
  DRAFT: 'Nháp',
  PUBLISHED: 'Đã đăng',
  HIDDEN: 'Đang ẩn',
  ONGOING: 'Đang diễn ra',
  COMPLETED: 'Đã kết thúc',
  CANCELLED: 'Đã hủy',
}

export function toOptions<K extends string>(labels: Record<K, string>): { value: K; label: string }[] {
  return (Object.entries(labels) as [K, string][]).map(([value, label]) => ({ value, label }))
}
