import { expect, test } from '@playwright/test'
import { accounts, fillRegistration, login, registerAttendee, session } from './helpers'

test('khách xem sự kiện, lọc và được đưa về đúng trang sau khi đăng nhập', async ({ page }) => {
  await page.goto('/')
  await expect(page.getByRole('heading', { name: 'Sự kiện sắp diễn ra' })).toBeVisible()

  await page.goto('/events?q=khong-co-su-kien-nay')
  await expect(page.getByText('Không tìm thấy sự kiện nào phù hợp')).toBeVisible()
  await page.getByRole('button', { name: 'Xóa bộ lọc' }).last().click()
  await page.locator('.event-card').first().click()
  await page.getByRole('button', { name: 'Đăng nhập để đăng ký' }).click()
  await expect(page).toHaveURL(/login\?redirect=/)
  await page.getByLabel('Email').fill(accounts.attendee.email)
  await page.getByLabel('Mật khẩu', { exact: true }).fill(accounts.attendee.password)
  await page.locator('form').getByRole('button', { name: 'Đăng nhập' }).click()
  await expect(page).toHaveURL(/\/events\/\d+$/)
})

test('sai mật khẩu ở lại trang đăng nhập và báo lỗi chung', async ({ page }) => {
  await page.goto('/login?redirect=https://example.test')
  await page.getByLabel('Email').fill(accounts.admin.email)
  await page.getByLabel('Mật khẩu', { exact: true }).fill('SaiMatKhau1')
  await page.locator('form').getByRole('button', { name: 'Đăng nhập' }).click()
  await expect(page.getByText('Email hoặc mật khẩu không đúng')).toBeVisible()
  await expect(page).toHaveURL(/login/)

  await page.getByLabel('Mật khẩu', { exact: true }).fill(accounts.admin.password)
  await page.locator('form').getByRole('button', { name: 'Đăng nhập' }).click()
  await expect(page).toHaveURL('/admin')
})

test('đăng xuất từ trang cần đăng nhập về trang chủ', async ({ page }) => {
  await login(page, accounts.checkin)
  await page.getByRole('button', { name: /^Tài khoản/ }).click()
  await page.getByRole('menuitem', { name: 'Đăng xuất' }).click()
  await expect(page).toHaveURL('/')
  await expect(page.getByRole('link', { name: 'Đăng nhập' })).toBeVisible()
})

test('mất mạng khi check-in thì báo lỗi ngay, không treo', async ({ browser }) => {
  const page = await session(browser, 'checkin')
  await page.goto('/check-in/1')
  await expect(page.getByText(/^\d+ \/ \d+$/)).toBeVisible()
  await page.context().setOffline(true)
  await page.getByLabel('Mã vé').fill('KHONGCO')
  await page.getByLabel('Mã vé').press('Enter')
  await expect(page.locator('.scan-error')).toContainText('Không kết nối được máy chủ')
  await page.context().close()
})

test('URL có ngày hoặc trang sai không làm hỏng trang', async ({ page }) => {
  await page.goto('/events?from=abc&page=99')
  await expect(page.locator('.event-card').first()).toBeVisible()
  await expect(page).not.toHaveURL(/page=99/)
})

test('email trùng báo ngay dưới ô, giữ dữ liệu trừ mật khẩu', async ({ browser, page }) => {
  const { user } = await registerAttendee(browser, 6)
  await page.goto('/register')
  await fillRegistration(page, user, 6)
  await expect(page.locator('.ant-form-item', { hasText: 'Email' })).toContainText('Email này đã được đăng ký')
  await expect(page.getByLabel('Họ tên')).toHaveValue(user.name)
  await expect(page.getByLabel('Mật khẩu', { exact: true })).toHaveValue('')
})

test('đổi mật khẩu không làm mất phiên, mật khẩu cũ hết dùng được', async ({ browser }) => {
  const { page, user } = await registerAttendee(browser, 7)
  await page.goto('/profile')
  await page.getByLabel('Mật khẩu hiện tại').fill(user.password)
  await page.getByLabel('Mật khẩu mới', { exact: true }).fill('MatKhauMoi456')
  await page.getByLabel('Nhập lại mật khẩu mới').fill('MatKhauMoi456')
  await page.getByRole('button', { name: 'Đổi mật khẩu' }).click()
  await expect(page.getByText('Đã đổi mật khẩu')).toBeVisible()
  await page.goto('/my-tickets')
  await expect(page.getByText('Bạn chưa có vé nào đang hiệu lực')).toBeVisible()

  const other = await (await browser.newContext()).newPage()
  await login(other, { email: user.email, password: 'MatKhauMoi456' })
})

test('người tham gia gõ thẳng URL khu quản trị nhận trang 403', async ({ browser }) => {
  const { page } = await registerAttendee(browser, 8)
  for (const path of ['/admin', '/admin/users', '/cashier', '/ledger', '/check-in']) {
    await page.goto(path)
    await expect(page.getByText('Bạn không có quyền truy cập trang này')).toBeVisible()
  }
})

const publicPaths = ['/', '/events', '/events/1', '/login', '/register', '/forgot-password']

test('trang công khai không tràn ngang ở 390px', async ({ page }) => {
  await page.setViewportSize({ width: 390, height: 844 })
  for (const path of publicPaths) {
    await page.goto(path)
    await expect(page.getByRole('heading').first()).toBeVisible()
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)
    expect(overflow, path).toBeLessThanOrEqual(0)
  }
})

const adminPaths = [
  '/admin',
  '/admin/events',
  '/admin/events/new',
  '/admin/events/1',
  '/admin/events/1/registrations',
  '/admin/categories',
  '/admin/users',
  '/ledger',
  '/check-in',
  '/check-in/1',
]

test('mọi trang Admin mở được ở 768px, không lỗi console, không tràn ngang', async ({ page }) => {
  const errors: string[] = []
  page.on('console', (m) => m.type() === 'error' && errors.push(m.text()))
  page.on('pageerror', (e) => errors.push(e.message))
  await login(page, accounts.admin)
  await page.setViewportSize({ width: 768, height: 1024 })
  for (const path of adminPaths) {
    await page.goto(path)
    await expect(page.locator('h1').first()).toBeVisible()
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth)
    expect(overflow, path).toBeLessThanOrEqual(0)
    const menuButton = (await page.locator('.ant-layout-sider-zero-width-trigger').boundingBox())!
    const heading = (await page.locator('h1').first().boundingBox())!
    expect(menuButton.y + menuButton.height, `${path}: nút menu không che tiêu đề`).toBeLessThanOrEqual(heading.y)
  }
  expect(errors).toEqual([])
})
