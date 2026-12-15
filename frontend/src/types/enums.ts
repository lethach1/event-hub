export type UserRole = 'ATTENDEE' | 'CASHIER' | 'CHECKIN' | 'ADMIN'

export type EventStatus =
  | 'DRAFT'
  | 'PUBLISHED'
  | 'HIDDEN'
  | 'ONGOING'
  | 'COMPLETED'
  | 'CANCELLED'

export type EventFormat = 'OFFLINE' | 'ONLINE'

export type RegistrationStatus =
  | 'WAITLISTED'
  | 'PENDING_PAYMENT'
  | 'CONFIRMED'
  | 'CHECKED_IN'
  | 'NO_SHOW'
  | 'CANCELLED'
  | 'EXPIRED'
  | 'REFUND_PENDING'
  | 'REFUNDED'

export type PaymentMethod = 'CASH' | 'TRANSFER'
