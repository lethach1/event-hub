import { apiGet, apiPost } from './http'
import type { PageResponse } from '../types/api'
import type {
  CashierRegistration,
  ConfirmPaymentPayload,
  ConfirmRefundPayload,
  PaymentConfirm,
  RefundConfirm,
} from '../types/cashier'

export const cashierApi = {
  registrations: (params?: { q?: string; page?: number; size?: number }) =>
    apiGet<PageResponse<CashierRegistration>>('/cashier/registrations', { params }),
  confirmPayment: (code: string, payload: ConfirmPaymentPayload) =>
    apiPost<PaymentConfirm>(`/cashier/registrations/${code}/confirm-payment`, payload),
  refunds: (params?: { q?: string; page?: number; size?: number }) =>
    apiGet<PageResponse<CashierRegistration>>('/cashier/refunds', { params }),
  confirmRefund: (code: string, payload: ConfirmRefundPayload) =>
    apiPost<RefundConfirm>(`/cashier/registrations/${code}/confirm-refund`, payload),
}
