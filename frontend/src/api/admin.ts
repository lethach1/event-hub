import { apiBlob, apiDelete, apiGet, apiPatch, apiPost, apiPostWithMessage, apiPut } from './http'
import type { PageResponse } from '../types/api'
import type { Category, EventDetail, EventFormPayload, EventListItem, EventQuery } from '../types/event'
import type { AdminUserCreatePayload, AdminUserQuery, UserProfile } from '../types/user'
import type { RegistrationStatus } from '../types/enums'
import type {
  Dashboard,
  EventCancelSummary,
  EventRegistrationRow,
  EventReport,
  StatusCounts,
} from '../types/admin'

interface RegistrationFilter {
  status?: RegistrationStatus
  q?: string
}

export const adminApi = {
  events: {
    list: (params?: EventQuery) => apiGet<PageResponse<EventListItem>>('/admin/events', { params }),
    detail: (id: number) => apiGet<EventDetail>(`/admin/events/${id}`),
    create: (payload: EventFormPayload) => apiPost<EventDetail>('/admin/events', payload),
    update: (id: number, payload: Partial<EventFormPayload>) =>
      apiPut<EventDetail>(`/admin/events/${id}`, payload),
    publish: (id: number) => apiPost<EventDetail>(`/admin/events/${id}/publish`),
    hide: (id: number) => apiPost<EventDetail>(`/admin/events/${id}/hide`),
    cancelSummary: (id: number) => apiGet<EventCancelSummary>(`/admin/events/${id}/cancel-summary`),
    cancel: (id: number, reason: string) =>
      apiPostWithMessage<EventDetail>(`/admin/events/${id}/cancel`, { reason }),
    clone: (id: number) => apiPost<EventDetail>(`/admin/events/${id}/clone`),
    remove: (id: number) => apiDelete(`/admin/events/${id}`),
    cover: (id: number, file: File) => {
      const form = new FormData()
      form.append('file', file)
      return apiPost<EventDetail>(`/admin/events/${id}/cover`, form)
    },
    registrations: (id: number, params?: RegistrationFilter & { page?: number; size?: number }) =>
      apiGet<PageResponse<EventRegistrationRow>>(`/admin/events/${id}/registrations`, { params }),
    registrationCounts: (id: number) => apiGet<StatusCounts>(`/admin/events/${id}/registrations/counts`),
    exportRegistrations: (id: number, params?: RegistrationFilter) =>
      apiBlob(`/admin/events/${id}/registrations/export`, { params }),
    report: (id: number) => apiGet<EventReport>(`/admin/events/${id}/report`),
    exportReport: (id: number) => apiBlob(`/admin/events/${id}/report/export`),
  },
  categories: {
    list: () => apiGet<Category[]>('/admin/categories'),
    create: (payload: { name: string; description?: string; isVisible?: boolean }) =>
      apiPost<Category>('/admin/categories', payload),
    update: (id: number, payload: { name?: string; description?: string; isVisible?: boolean }) =>
      apiPut<Category>(`/admin/categories/${id}`, payload),
    remove: (id: number) => apiDelete(`/admin/categories/${id}`),
  },
  users: {
    list: (params?: AdminUserQuery) =>
      apiGet<PageResponse<UserProfile>>('/admin/users', { params }),
    create: (payload: AdminUserCreatePayload) => apiPost<UserProfile>('/admin/users', payload),
    setActive: (id: number, isActive: boolean) =>
      apiPatch<UserProfile>(`/admin/users/${id}/active`, { isActive }),
    unblock: (id: number) => apiPatch<UserProfile>(`/admin/users/${id}/unblock-registration`),
  },
  dashboard: (params?: { from?: string; to?: string }) =>
    apiGet<Dashboard>('/admin/dashboard', { params }),
}
