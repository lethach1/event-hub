import type { EventFormat, EventStatus, RegistrationStatus } from './enums'

export interface EventListItem {
  id: number
  title: string
  coverImage?: string | null
  categoryId?: number
  categoryName?: string
  format: EventFormat
  location?: string | null
  /** Trống khi sự kiện vừa được nhân bản (UC-18). */
  startAt?: string | null
  endAt?: string | null
  registerCloseAt?: string | null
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
  hasRegistrations: boolean
  registrationOpen: boolean
  myRegistrationCode?: string | null
  myRegistrationStatus?: RegistrationStatus | null
  averageRating?: number | null
  reviewCount: number
  cancelReason?: string | null
  createdAt?: string
  updatedAt?: string
}

export interface HomeData {
  upcoming: EventListItem[]
  fewSeats: EventListItem[]
}

export interface EventQuery {
  categoryId?: number
  format?: EventFormat
  freeOnly?: boolean
  paidOnly?: boolean
  hasSeats?: boolean
  status?: EventStatus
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
  registerOpenAt?: string | null
  registerCloseAt?: string | null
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

export interface Review {
  reviewerName: string
  rating: number
  comment?: string | null
  createdAt: string
}

export interface Category {
  id: number
  name: string
  description?: string | null
  isVisible?: boolean
}
