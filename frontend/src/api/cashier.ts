import { apiGet, apiPostWithMessage } from './http'
import type { PageResponse } from '../types/api'
import type {
  CashierQuery,
  CashierRegistration,
  ConfirmPaymentPayload,
  ConfirmRefundPayload,
  PaymentConfirm,
  RefundConfirm,
} from '../types/cashier'

export const cashierApi = {
  registrations: (params?: CashierQuery) =>
    apiGet<PageResponse<CashierRegistration>>('/cashier/registrations', { params }),
  registration: (code: string) =>
    apiGet<CashierRegistration>(`/cashier/registrations/${encodeURIComponent(code)}`),
  confirmPayment: (code: string, payload: ConfirmPaymentPayload) =>
    apiPostWithMessage<PaymentConfirm>(`/cashier/registrations/${code}/confirm-payment`, payload),
  refunds: (params?: CashierQuery) =>
    apiGet<PageResponse<CashierRegistration>>('/cashier/refunds', { params }),
  confirmRefund: (code: string, payload: ConfirmRefundPayload) =>
    apiPostWithMessage<RefundConfirm>(`/cashier/registrations/${code}/confirm-refund`, payload),
}
