import { expect, type Browser, type Page } from '@playwright/test'

/** Tài khoản demo trong docs/sql/seed.sql. */
export const accounts = {
  admin: { email: 'admin@eventhub.local', password: 'Admin@12345' },
  cashier: { email: 'cashier@eventhub.local', password: 'Cashier@12345' },
  checkin: { email: 'checkin@eventhub.local', password: 'Checkin@12345' },
  attendee: { email: 'attendee@eventhub.local', password: 'Attendee@12345' },
}

export type StaffRole = 'admin' | 'cashier' | 'checkin'

/** Phiên đăng nhập do staff.setup.ts lưu lại, dùng chung cho cả lượt chạy. */
export const stateFile = (role: StaffRole) => `test-results/.auth/${role}.json`

export const runId = Date.now().toString().slice(-8)

export async function login(page: Page, account: { email: string; password: string }) {
  await page.goto('/login')
  await page.getByLabel('Email').fill(account.email)
  await page.getByLabel('Mật khẩu', { exact: true }).fill(account.password)
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).last().click()
  await expect(page).not.toHaveURL(/login/)
}

export async function session(browser: Browser, role: StaffRole): Promise<Page> {
  return (await browser.newContext({ storageState: stateFile(role) })).newPage()
}

export interface Attendee {
  name: string
  email: string
  password: string
}

export async function registerAttendee(browser: Browser, index: number): Promise<{ page: Page; user: Attendee }> {
  const page = await (await browser.newContext()).newPage()
  const user = { name: `Khách E2E ${runId}-${index}`, email: `e2e${runId}${index}@example.test`, password: 'MatKhau123' }
  await page.goto('/register')
  await fillRegistration(page, user, index)
  await expect(page).toHaveURL(/\/$/)
  return { page, user }
}

export async function fillRegistration(page: Page, user: Attendee, index: number) {
  await page.getByLabel('Họ tên').fill(user.name)
  await page.getByLabel('Email').fill(user.email)
  await page.getByLabel('Số điện thoại').fill(`09${runId.slice(-7)}${index}`)
  await page.getByLabel('Mật khẩu', { exact: true }).fill(user.password)
  await page.getByLabel('Nhập lại mật khẩu').fill(user.password)
  await page.locator('form').getByRole('button', { name: 'Đăng ký' }).click()
}

function pickerText(date: Date): string {
  const parts = new Intl.DateTimeFormat('en-GB', {
    timeZone: 'Asia/Ho_Chi_Minh',
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  }).format(date)
  return parts.replace(',', '')
}

/** Tạo và đăng sự kiện bắt đầu sau `startsInMinutes` phút, trả về mã sự kiện. */
export async function publishEvent(
  admin: Page,
  event: { title: string; price?: number; capacity?: number; startsInMinutes?: number },
): Promise<string> {
  await admin.goto('/admin/events/new')
  await admin.getByLabel('Tiêu đề').fill(event.title)
  await admin.getByLabel('Danh mục').click()
  await admin.locator('.ant-select-item-option').first().click()
  await admin.getByLabel('Địa điểm').fill('Hội trường A1')
  const start = Date.now() + (event.startsInMinutes ?? 30) * 60_000
  await fillTime(admin, 'Bắt đầu', new Date(start))
  await fillTime(admin, 'Kết thúc', new Date(start + 2 * 3_600_000))
  if (event.price) await admin.getByLabel('Giá vé').fill(String(event.price))
  await admin.getByLabel('Sức chứa').fill(String(event.capacity ?? 20))
  await admin.getByRole('button', { name: 'Lưu nháp' }).click()
  await expect(admin).toHaveURL(/events\/\d+$/)
  await admin.getByRole('button', { name: 'Lưu và đăng' }).click()
  await expect(admin.getByText('Đã đăng', { exact: true })).toBeVisible()
  return admin.url().split('/').pop()!
}

async function fillTime(page: Page, label: string, date: Date) {
  const input = page.getByLabel(label, { exact: true })
  await input.click()
  await input.fill(pickerText(date))
  await input.press('Enter')
}

/** Đăng ký sự kiện từ trang chi tiết, trả về mã đăng ký. */
export async function registerFor(page: Page, eventId: string, button = 'Đăng ký tham gia'): Promise<string> {
  await page.goto(`/events/${eventId}`)
  await page.getByRole('button', { name: button }).click()
  await expect(page).toHaveURL(/my-tickets\/.+/)
  return page.url().split('/').pop()!
}
