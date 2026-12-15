import { Navigate } from 'react-router-dom'
import { useAuth } from './AuthContext'

export function GuestOnly({ children }: { children: React.ReactNode }) {
  const { isAuthenticated, landingPath } = useAuth()
  if (isAuthenticated) {
    return <Navigate to={landingPath} replace />
  }
  return children
}
