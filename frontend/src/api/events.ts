import { apiGet, apiPostWithMessage } from './http'
import type { PageResponse } from '../types/api'
import type { EventDetail, EventListItem, EventQuery, HomeData, Review } from '../types/event'
import type { RegistrationDetail } from '../types/registration'

export const eventsApi = {
  home: () => apiGet<HomeData>('/home'),
  list: (params: EventQuery) => apiGet<PageResponse<EventListItem>>('/events', { params }),
  detail: (id: number) => apiGet<EventDetail>(`/events/${id}`),
  reviews: (id: number, params?: { page?: number; size?: number }) =>
    apiGet<PageResponse<Review>>(`/events/${id}/reviews`, { params }),
  register: (eventId: number) =>
    apiPostWithMessage<RegistrationDetail>(`/events/${eventId}/registrations`),
}
