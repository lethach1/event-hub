import { apiGet } from './http'
import type { PaymentInfo } from '../types/registration'

export const settingsApi = {
  paymentInfo: () => apiGet<PaymentInfo>('/settings/payment-info'),
}
