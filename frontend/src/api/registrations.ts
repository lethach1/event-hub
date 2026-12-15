import { apiGet, apiPost } from './http'
import type { PageResponse } from '../types/api'
import type { Feedback, FeedbackPayload, RegistrationDetail, RegistrationListItem } from '../types/registration'
import type { RegistrationStatus } from '../types/enums'

export const registrationsApi = {
  myList: (params?: { status?: RegistrationStatus; page?: number; size?: number }) =>
    apiGet<PageResponse<RegistrationListItem>>('/my/registrations', { params }),
  myDetail: (code: string) => apiGet<RegistrationDetail>(`/my/registrations/${code}`),
  cancel: (code: string, reason?: string) =>
    apiPost<RegistrationDetail>(`/my/registrations/${code}/cancel`, { reason }),
  leaveWaitlist: (code: string) =>
    apiPost<RegistrationDetail>(`/my/registrations/${code}/leave-waitlist`),
  feedback: (code: string, payload: FeedbackPayload) =>
    apiPost<Feedback>(`/my/registrations/${code}/feedback`, payload),
}
