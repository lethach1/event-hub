export interface Dashboard {
  activeUsers: number
  publishedEvents: number
  totalRegistrations: number
  checkedIn: number
  receiptTotal: number
  payoutRefundTotal: number
  penaltyTotal: number
  netRevenue: number
}

export interface EventReport {
  eventId: number
  title: string
  capacity: number
  seatsUsed: number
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
}
