import { createContext, useContext, useMemo, useState, type ReactNode } from 'react'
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
  const [token, setToken] = useState<string | null>(() => getToken())
  const [user, setUser] = useState<UserProfile | null>(() => getStoredUser())

  const value = useMemo<AuthContextValue>(
    () => ({
      token,
      user,
      isAuthenticated: Boolean(token && user),
      setSession: (auth) => {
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
        clearAuth()
        setToken(null)
        setUser(null)
      },
      landingPath: user ? landingPathForRole(user.role) : '/',
    }),
    [token, user],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used within AuthProvider')
  return ctx
}
