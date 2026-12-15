import { apiGet, apiPost } from './http'
import type { CheckInEvent, CheckInStats, ScanResult } from '../types/checkin'

export const checkinApi = {
  events: () => apiGet<CheckInEvent[]>('/checkin/events'),
  scan: (eventId: number, value: string) =>
    apiPost<ScanResult>(`/checkin/events/${eventId}/scan`, {
      code: value,
      qrToken: value,
    }),
  stats: (eventId: number) => apiGet<CheckInStats>(`/checkin/events/${eventId}/stats`),
}
