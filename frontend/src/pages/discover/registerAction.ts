import type { EventDetail } from '../../types/event'
import type { UserRole } from '../../types/enums'

export type RegisterAction =
  | { kind: 'hidden' }
  | { kind: 'login'; label: string }
  | { kind: 'ticket'; label: string; code: string }
  | { kind: 'register'; label: string }
  | { kind: 'disabled'; label: string }

type ActionInput = Pick<EventDetail, 'registrationOpen' | 'seatsLeft' | 'waitlistEnabled' | 'myRegistrationCode'>

/** Nút hành động ở trang chi tiết theo bảng tình huống UC-07. */
export function registerAction(event: ActionInput, role: UserRole | undefined): RegisterAction {
  if (role && role !== 'ATTENDEE') return { kind: 'hidden' }
  if (event.myRegistrationCode) return { kind: 'ticket', label: 'Xem vé của tôi', code: event.myRegistrationCode }
  if (!event.registrationOpen) return { kind: 'disabled', label: 'Đã đóng đăng ký' }
  const full = event.seatsLeft <= 0
  if (full && !event.waitlistEnabled) return { kind: 'disabled', label: 'Đã đủ chỗ' }
  if (!role) return { kind: 'login', label: 'Đăng nhập để đăng ký' }
  return { kind: 'register', label: full ? 'Vào danh sách chờ' : 'Đăng ký tham gia' }
}
