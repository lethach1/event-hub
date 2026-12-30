import { apiGet, apiPatch } from './http'
import type { PageResponse } from '../types/api'
import type { LedgerEvent, LedgerFilter, LedgerItem, LedgerSummary } from '../types/cashier'

export const ledgerApi = {
  list: (params?: LedgerFilter & { page?: number; size?: number }) =>
    apiGet<PageResponse<LedgerItem>>('/ledger', { params }),
  summary: (params?: LedgerFilter) => apiGet<LedgerSummary>('/ledger/summary', { params }),
  events: () => apiGet<LedgerEvent[]>('/ledger/events'),
  detail: (voucherCode: string) => apiGet<LedgerItem>(`/ledger/${voucherCode}`),
  updateNote: (voucherCode: string, adjustmentNote: string) =>
    apiPatch<LedgerItem>(`/ledger/${voucherCode}/adjustment-note`, { adjustmentNote }),
}
