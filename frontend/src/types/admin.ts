import type { EventStatus, RegistrationStatus } from './enums'
import type { EventListItem } from './event'

export interface Dashboard {
  activeUsers: number
  publishedEvents: number
  openEvents: number
  eventsInPeriod: number
  totalRegistrations: number
  validTickets: number
  checkedIn: number
  checkInRate?: number | null
  receiptTotal: number
  payoutRefundTotal: number
  penaltyTotal: number
  netRevenue: number
  pendingPayments: number
  pendingRefunds: number
  upcomingEvents: EventListItem[]
}

export type StatusCounts = Partial<Record<RegistrationStatus, number>>

export interface EventReport {
  eventId: number
  title: string
  eventStatus: EventStatus
  startAt?: string | null
  endAt?: string | null
  capacity: number
  seatsUsed: number
  statusCounts: StatusCounts
  totalRegistrations: number
  confirmed: number
  checkedIn: number
  noShow: number
  cancelled: number
  waitlisted: number
  checkInRate?: number | null
  receiptTotal: number
  refundTotal: number
  penaltyTotal: number
  netRevenue: number
  averageRating?: number | null
  reviewCount: number
}

export interface EventCancelSummary {
  paidTickets: number
  refundTotal: number
  otherRegistrations: number
}

export interface EventRegistrationRow {
  id: number
  code: string
  attendeeName: string
  attendeeEmail: string
  attendeePhone: string
  status: RegistrationStatus
  amountDue: number
  receiptCode?: string | null
  registeredAt: string
  checkedInAt?: string | null
}
