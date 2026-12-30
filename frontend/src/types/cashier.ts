import type { PaymentMethod, RegistrationStatus } from './enums'

export interface CashierRegistration {
  id: number
  code: string
  status: RegistrationStatus
  amountDue: number
  holdExpiresAt?: string | null
  registeredAt: string
  attendeeName: string
  attendeeEmail: string
  attendeePhone: string
  eventId: number
  eventTitle: string
  receiptCode?: string | null
  amountReceived?: number | null
  cancelReason?: string | null
  cancelledByName?: string | null
  cancelledByOrganizer?: boolean | null
  /** Sự kiện do ban tổ chức hủy: tiền phạt khóa ở 0đ (BR-13). */
  penaltyLocked: boolean
}

export interface CashierQuery {
  q?: string
  eventId?: number
  status?: RegistrationStatus
  allStatuses?: boolean
  page?: number
  size?: number
}

export interface Receipt {
  id: number
  code: string
  registrationCode: string
  amount: number
  method: PaymentMethod
  transactionRef?: string | null
  note?: string | null
  adjustmentNote?: string | null
  createdAt: string
}

export interface Payout {
  id: number
  code: string
  registrationCode: string
  receiptCode?: string
  amountReceived: number
  penaltyAmount: number
  refundAmount: number
  penaltyReason?: string | null
  method: PaymentMethod
  transactionRef?: string | null
  adjustmentNote?: string | null
  createdAt: string
}

export interface PaymentConfirm {
  registration: CashierRegistration
  receipt: Receipt
}

export interface RefundConfirm {
  registration: CashierRegistration
  payout: Payout
}

export interface LedgerItem {
  voucherType: 'PT' | 'PC'
  voucherCode: string
  registrationCode?: string
  eventId?: number
  eventTitle?: string
  attendeeName?: string
  attendeeEmail?: string
  amount: number
  penaltyAmount?: number | null
  refundAmount?: number | null
  penaltyReason?: string | null
  receiptCode?: string | null
  method: PaymentMethod
  transactionRef?: string | null
  note?: string | null
  adjustmentNote?: string | null
  adjustedByName?: string | null
  adjustedAt?: string | null
  createdByName?: string | null
  createdAt: string
}

export interface LedgerFilter {
  type?: 'ALL' | 'PT' | 'PC'
  eventId?: number
  from?: string
  to?: string
}

export interface LedgerSummary {
  receiptTotal: number
  refundTotal: number
  penaltyTotal: number
  balance: number
}

export interface LedgerEvent {
  id: number
  title: string
}

export interface ConfirmPaymentPayload {
  method: PaymentMethod
  transactionRef?: string
  note?: string
}

export interface ConfirmRefundPayload {
  method: PaymentMethod
  penaltyAmount: number
  penaltyReason?: string
  transactionRef?: string
}
