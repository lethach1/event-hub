import type { UserRole } from './enums'

export interface UserProfile {
  id: number
  fullName: string
  email: string
  phone: string
  role: UserRole
  reputationPoint?: number
  blockedUntil?: string | null
  isActive?: boolean
  createdAt?: string
}

export interface AuthToken {
  accessToken: string
  tokenType: string
  expiresInMs: number
  user: UserProfile
}

export interface LoginPayload {
  email: string
  password: string
}

export interface RegisterPayload {
  fullName: string
  email: string
  phone: string
  password: string
  confirmPassword: string
}

export interface UpdateProfilePayload {
  fullName: string
  phone: string
}

export interface ChangePasswordPayload {
  currentPassword: string
  newPassword: string
  confirmPassword: string
}

export interface ResetPasswordPayload {
  token: string
  newPassword: string
  confirmPassword: string
}

export interface AdminUserQuery {
  role?: UserRole
  isActive?: boolean
  q?: string
  page?: number
  size?: number
}

export interface AdminUserCreatePayload {
  fullName: string
  email: string
  phone: string
  password: string
  role: UserRole
}
