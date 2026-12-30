import { describe, expect, it } from 'vitest'
import { registerAction } from './registerAction'

const open = { registrationOpen: true, seatsLeft: 5, waitlistEnabled: true, myRegistrationCode: null }

describe('registerAction (UC-07)', () => {
  it.each([
    ['chưa đăng nhập', open, undefined, 'login', 'Đăng nhập để đăng ký'],
    ['còn chỗ, trong hạn', open, 'ATTENDEE', 'register', 'Đăng ký tham gia'],
    ['hết chỗ, có danh sách chờ', { ...open, seatsLeft: 0 }, 'ATTENDEE', 'register', 'Vào danh sách chờ'],
    ['hết chỗ, không có danh sách chờ', { ...open, seatsLeft: 0, waitlistEnabled: false }, 'ATTENDEE', 'disabled', 'Đã đủ chỗ'],
    ['ngoài hạn', { ...open, registrationOpen: false }, 'ATTENDEE', 'disabled', 'Đã đóng đăng ký'],
    ['đã có vé, dù đã đóng đăng ký', { ...open, registrationOpen: false, myRegistrationCode: 'EVH-1' }, 'ATTENDEE', 'ticket', 'Xem vé của tôi'],
  ] as const)('%s', (_, event, role, kind, label) => {
    expect(registerAction(event, role)).toMatchObject({ kind, label })
  })

  it.each(['ADMIN', 'CASHIER', 'CHECKIN'] as const)('không hiện nút với vai trò %s', (role) => {
    expect(registerAction(open, role)).toEqual({ kind: 'hidden' })
  })
})
