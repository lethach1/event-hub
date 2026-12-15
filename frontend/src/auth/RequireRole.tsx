import type { UserRole } from '../types/enums'
import { ForbiddenPage } from '../components/ForbiddenPage'
import { useAuth } from './AuthContext'
import { RequireAuth } from './RequireAuth'

export function RequireRole({
  roles,
  children,
}: {
  roles: UserRole[]
  children: React.ReactNode
}) {
  return (
    <RequireAuth>
      <RoleGate roles={roles}>{children}</RoleGate>
    </RequireAuth>
  )
}

function RoleGate({ roles, children }: { roles: UserRole[]; children: React.ReactNode }) {
  const { user } = useAuth()
  if (!user || !roles.includes(user.role)) {
    return <ForbiddenPage />
  }
  return children
}
