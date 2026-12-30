import type { UserRole } from '../types/enums'

export function landingPathForRole(role: UserRole): string {
  switch (role) {
    case 'CASHIER':
      return '/cashier'
    case 'CHECKIN':
      return '/check-in'
    case 'ADMIN':
      return '/admin'
    case 'ATTENDEE':
    default:
      return '/'
  }
}
