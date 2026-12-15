import type { EventStatus, RegistrationStatus } from './enums'

export interface CheckInEvent {
  id: number
  title: string
  startAt: string
  endAt: string
  status: EventStatus
  checkinOpenMinutes?: number
}

export interface CheckInStats {
  eventId: number
  checkedIn: number
  confirmed: number
  totalExpected: number
}

export interface ScanResult {
  code?: string
  messageCode: string
  message: string
  attendeeName?: string
  status?: RegistrationStatus
  checkedInAt?: string | null
}
