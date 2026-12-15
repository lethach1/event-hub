import type { PaymentMethod, RegistrationStatus } from './enums'
import type { RegistrationDetail } from './registration'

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
  registration: RegistrationDetail
  receipt: Receipt
}

export interface RefundConfirm {
  registration: RegistrationDetail
  payout: Payout
}

export interface LedgerItem {
  voucherType: 'PT' | 'PC' | string
  voucherCode: string
  registrationCode?: string
  amount: number
  penaltyAmount?: number | null
  refundAmount?: number | null
  method: PaymentMethod
  adjustmentNote?: string | null
  createdAt: string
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
  note?: string
}
