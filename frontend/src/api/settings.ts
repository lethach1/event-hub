import { apiGet } from './http'
import type { Organization, PaymentInfo } from '../types/registration'

export const settingsApi = {
  organization: () => apiGet<Organization>('/settings/organization'),
  paymentInfo: () => apiGet<PaymentInfo>('/settings/payment-info'),
}
