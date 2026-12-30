import { apiPost, apiPostWithMessage } from './http'
import type { AuthToken, LoginPayload, RegisterPayload, ResetPasswordPayload } from '../types/user'

export const authApi = {
  login: (payload: LoginPayload) => apiPost<AuthToken>('/auth/login', payload),
  register: (payload: RegisterPayload) => apiPost<AuthToken>('/auth/register', payload),
  forgotPassword: (email: string) => apiPostWithMessage<void>('/auth/forgot-password', { email }),
  resetPassword: (payload: ResetPasswordPayload) => apiPost<void>('/auth/reset-password', payload),
}
