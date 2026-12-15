import type { RegistrationStatus } from './enums'

export interface RegistrationListItem {
  id: number
  code: string
  eventId: number
  eventTitle: string
  eventStartAt: string
  status: RegistrationStatus
  amountDue: number
  registeredAt: string
  holdExpiresAt?: string | null
}

export interface RegistrationDetail {
  id: number
  code: string
  qrToken?: string | null
  eventId: number
  eventTitle: string
  eventStartAt: string
  eventEndAt: string
  eventLocation?: string | null
  ticketPrice: number
  status: RegistrationStatus
  amountDue: number
  holdExpiresAt?: string | null
  registeredAt: string
  checkedInAt?: string | null
  cancelReason?: string | null
  createdAt?: string
}

export interface PaymentInfo {
  orgName?: string
  orgAddress?: string
  bankName?: string
  accountNo?: string
  accountName?: string
  transferNoteTemplate?: string
}

export interface FeedbackPayload {
  rating: number
  comment?: string
}

export interface Feedback {
  id: number
  registrationCode: string
  rating: number
  comment?: string | null
  createdAt: string
}
