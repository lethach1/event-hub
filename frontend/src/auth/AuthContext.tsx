import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import type { AuthToken, UserProfile } from '../types/user'
import { clearAuth, getStoredUser, getToken, saveAuth } from './storage'
import { landingPathForRole } from './roleRedirect'

interface AuthContextValue {
  token: string | null
  user: UserProfile | null
  isAuthenticated: boolean
  setSession: (auth: AuthToken) => void
  updateUser: (user: UserProfile) => void
  logout: () => void
  landingPath: string
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [token, setToken] = useState<string | null>(() => getToken())
  const [user, setUser] = useState<UserProfile | null>(() => getStoredUser())

  // Tab khác đổi tài khoản thì tab này phải đổi theo, nếu không sẽ thao tác dưới tên người kia.
  useEffect(() => {
    const onStorage = () => {
      if (getStoredUser()?.id !== user?.id) window.location.reload()
    }
    window.addEventListener('storage', onStorage)
    return () => window.removeEventListener('storage', onStorage)
  }, [user?.id])

  const value = useMemo<AuthContextValue>(
    () => ({
      token,
      user,
      isAuthenticated: Boolean(token && user),
      setSession: (auth) => {
        // Dữ liệu đã tải gắn với người dùng trước, không được để lọt sang phiên mới.
        if (auth.user.id !== user?.id) queryClient.clear()
        saveAuth(auth.accessToken, auth.user)
        setToken(auth.accessToken)
        setUser(auth.user)
      },
      updateUser: (next) => {
        const t = getToken()
        if (t) saveAuth(t, next)
        setUser(next)
      },
      logout: () => {
        // Tải lại từ đầu: xóa sạch dữ liệu của phiên cũ và về trang chủ, không bị trang đang mở đẩy sang đăng nhập.
        clearAuth()
        window.location.assign('/')
      },
      landingPath: user ? landingPathForRole(user.role) : '/',
    }),
    [token, user, queryClient],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within AuthProvider')
  return ctx
}
