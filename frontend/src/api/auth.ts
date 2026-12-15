import { apiPost } from './http'
import type { AuthToken, LoginPayload, RegisterPayload } from '../types/user'

export const authApi = {
  login: (payload: LoginPayload) => apiPost<AuthToken>('/auth/login', payload),
  register: (payload: RegisterPayload) => apiPost<AuthToken>('/auth/register', payload),
  forgotPassword: (email: string) => apiPost<{ message?: string }>('/auth/forgot-password', { email }),
  resetPassword: (token: string, newPassword: string) =>
    apiPost<void>('/auth/reset-password', { token, newPassword }),
}
