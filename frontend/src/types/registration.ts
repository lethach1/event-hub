import type { EventFormat, EventStatus, RegistrationStatus } from './enums'

export interface RegistrationListItem {
  id: number
  code: string
  eventId: number
  eventTitle: string
  eventStartAt: string
  eventEndAt: string
  status: RegistrationStatus
  amountDue: number
  registeredAt: string
  holdExpiresAt?: string | null
  canCancel: boolean
  canFeedback: boolean
}

export type RegistrationGroup = 'ACTIVE' | 'HISTORY'

export interface RegistrationDetail {
  id: number
  code: string
  qrToken?: string | null
  eventId: number
  eventTitle: string
  eventStatus: EventStatus
  eventPageVisible: boolean
  eventFormat: EventFormat
  eventStartAt: string
  eventEndAt: string
  eventLocation?: string | null
  eventOnlineLink?: string | null
  ticketPrice: number
  status: RegistrationStatus
  amountDue: number
  holdExpiresAt?: string | null
  registeredAt: string
  checkedInAt?: string | null
  cancelReason?: string | null
  cancelledByOrganizer?: boolean | null
  createdAt?: string
  updatedAt?: string
  waitlistPosition?: number | null
  canCancel: boolean
  cancelDeadline?: string | null
  receiptCode?: string | null
  amountReceived?: number | null
  payoutCode?: string | null
  penaltyAmount?: number | null
  penaltyReason?: string | null
  refundAmount?: number | null
  canFeedback: boolean
  feedbackRating?: number | null
  feedbackComment?: string | null
}

export interface Organization {
  name: string
  address: string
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
