import type { EventFormat, EventStatus } from './enums'

export interface EventListItem {
  id: number
  title: string
  coverImage?: string | null
  categoryId?: number
  categoryName?: string
  format: EventFormat
  location?: string | null
  startAt: string
  endAt: string
  ticketPrice: number
  capacity: number
  seatsUsed: number
  seatsLeft: number
  status: EventStatus
}

export interface EventDetail extends EventListItem {
  description?: string | null
  onlineLink?: string | null
  registerOpenAt?: string | null
  registerCloseAt?: string | null
  holdHours?: number
  waitlistEnabled?: boolean
  reminderEnabled?: boolean
  reminderHours1?: number
  reminderHours2?: number | null
  selfCancelEnabled?: boolean
  selfCancelBeforeHours?: number
  checkinOpenMinutes?: number
  feedbackEnabled?: boolean
  noshowPenaltyEnabled?: boolean
  cancelReason?: string | null
  createdAt?: string
  updatedAt?: string
}

export interface HomeData {
  upcoming: EventListItem[]
}

export interface EventQuery {
  categoryId?: number
  format?: EventFormat
  freeOnly?: boolean
  paidOnly?: boolean
  hasSeats?: boolean
  from?: string
  to?: string
  q?: string
  page?: number
  size?: number
}

export interface EventFormPayload {
  title: string
  description?: string
  categoryId: number
  format: EventFormat
  location?: string
  onlineLink?: string
  startAt: string
  endAt: string
  registerOpenAt?: string
  registerCloseAt?: string
  ticketPrice: number
  capacity: number
  holdHours?: number
  waitlistEnabled?: boolean
  reminderEnabled?: boolean
  reminderHours1?: number
  reminderHours2?: number | null
  selfCancelEnabled?: boolean
  selfCancelBeforeHours?: number
  checkinOpenMinutes?: number
  feedbackEnabled?: boolean
  noshowPenaltyEnabled?: boolean
}

export interface Category {
  id: number
  name: string
  description?: string | null
  isVisible?: boolean
}
