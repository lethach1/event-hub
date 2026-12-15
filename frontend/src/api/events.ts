import { apiGet, apiPost } from './http'
import type { PageResponse } from '../types/api'
import type { EventDetail, EventListItem, EventQuery, HomeData } from '../types/event'
import type { RegistrationDetail } from '../types/registration'

export const eventsApi = {
  home: () => apiGet<HomeData>('/home'),
  list: (params: EventQuery) => apiGet<PageResponse<EventListItem>>('/events', { params }),
  detail: (id: number) => apiGet<EventDetail>(`/events/${id}`),
  register: (eventId: number) => apiPost<RegistrationDetail>(`/events/${eventId}/registrations`),
}
