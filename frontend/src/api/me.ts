import { apiGet, apiPut } from './http'
import type { AuthToken, ChangePasswordPayload, UpdateProfilePayload, UserProfile } from '../types/user'

export const meApi = {
  get: () => apiGet<UserProfile>('/me'),
  update: (payload: UpdateProfilePayload) => apiPut<UserProfile>('/me', payload),
  changePassword: (payload: ChangePasswordPayload) => apiPut<AuthToken>('/me/password', payload),
}
