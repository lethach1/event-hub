import type { UserRole } from '../types/enums'

export function landingPathForRole(role: UserRole): string {
  switch (role) {
    case 'CASHIER':
      return '/thu-ngan'
    case 'CHECKIN':
      return '/check-in'
    case 'ADMIN':
      return '/quan-tri'
    case 'ATTENDEE':
    default:
      return '/'
  }
}
