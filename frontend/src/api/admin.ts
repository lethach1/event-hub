import { apiBlob, apiDelete, apiGet, apiPatch, apiPost, apiPut } from './http'
import type { PageResponse } from '../types/api'
import type { Category, EventDetail, EventFormPayload, EventListItem, EventQuery } from '../types/event'
import type { RegistrationListItem } from '../types/registration'
import type { AdminUserCreatePayload, UserProfile } from '../types/user'
import type { UserRole } from '../types/enums'
import type { Dashboard, EventReport } from '../types/admin'

export const adminApi = {
  events: {
    list: (params?: EventQuery) => apiGet<PageResponse<EventListItem>>('/admin/events', { params }),
    detail: (id: number) => apiGet<EventDetail>(`/admin/events/${id}`),
    create: (payload: EventFormPayload) => apiPost<EventDetail>('/admin/events', payload),
    update: (id: number, payload: Partial<EventFormPayload>) =>
      apiPut<EventDetail>(`/admin/events/${id}`, payload),
    publish: (id: number) => apiPost<EventDetail>(`/admin/events/${id}/publish`),
    hide: (id: number) => apiPost<EventDetail>(`/admin/events/${id}/hide`),
    cancel: (id: number, reason: string) =>
      apiPost<EventDetail>(`/admin/events/${id}/cancel`, { reason }),
    clone: (id: number) => apiPost<EventDetail>(`/admin/events/${id}/clone`),
    remove: (id: number) => apiDelete(`/admin/events/${id}`),
    cover: (id: number, file: File) => {
      const form = new FormData()
      form.append('file', file)
      return apiPost<EventDetail>(`/admin/events/${id}/cover`, form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
    },
    registrations: (id: number, params?: { page?: number; size?: number }) =>
      apiGet<PageResponse<RegistrationListItem>>(`/admin/events/${id}/registrations`, { params }),
    exportRegistrations: (id: number) => apiBlob(`/admin/events/${id}/registrations/export`),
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
    list: (params?: { role?: UserRole; page?: number; size?: number }) =>
      apiGet<PageResponse<UserProfile>>('/admin/users', { params }),
    create: (payload: AdminUserCreatePayload) => apiPost<UserProfile>('/admin/users', payload),
    setActive: (id: number, isActive: boolean) =>
      apiPatch<UserProfile>(`/admin/users/${id}/active`, { isActive }),
    unblock: (id: number) => apiPatch<UserProfile>(`/admin/users/${id}/unblock-registration`),
  },
  dashboard: (params?: { from?: string; to?: string }) =>
    apiGet<Dashboard>('/admin/dashboard', { params }),
}
