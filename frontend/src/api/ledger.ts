import { apiGet, apiPatch } from './http'
import type { PageResponse } from '../types/api'
import type { LedgerItem } from '../types/cashier'

export const ledgerApi = {
  list: (params?: { type?: string; from?: string; to?: string; page?: number; size?: number }) =>
    apiGet<PageResponse<LedgerItem>>('/ledger', { params }),
  detail: (voucherCode: string) => apiGet<LedgerItem>(`/ledger/${voucherCode}`),
  updateNote: (voucherCode: string, adjustmentNote: string) =>
    apiPatch<LedgerItem>(`/ledger/${voucherCode}/adjustment-note`, { adjustmentNote }),
}
