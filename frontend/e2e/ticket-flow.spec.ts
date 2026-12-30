import { expect, test, type Page } from '@playwright/test'
import { publishEvent, registerAttendee, registerFor, runId, session } from './helpers'

test.describe.configure({ mode: 'parallel' })

let admin: Page
let cashier: Page
let checkin: Page

test.beforeAll(async ({ browser }) => {
  admin = await session(browser, 'admin')
  cashier = await session(browser, 'cashier')
  checkin = await session(browser, 'checkin')
})

test('vé có phí: đăng ký, thu tiền, nhận QR, check-in một lần', async ({ browser }) => {
  const eventId = await publishEvent(admin, { title: `Vé có phí ${runId}`, price: 150000 })
  const { page, user } = await registerAttendee(browser, 1)

  const code = await registerFor(page, eventId)
  await expect(page.getByText(/Thanh toán trước/).first()).toBeVisible()
  await expect(page.locator('.ticket-qr')).toHaveCount(0)

  await cashier.goto(`/cashier?q=${encodeURIComponent(user.name)}`)
  await expect(cashier.getByRole('row', { name: new RegExp(code) })).toContainText('150.000đ')
  await cashier.getByRole('row', { name: new RegExp(code) }).getByRole('button', { name: 'Thu tiền' }).click()
  await cashier.getByRole('button', { name: 'Xác nhận đã thu' }).click()
  await expect(cashier.getByRole('heading', { name: /Phiếu thu PT-\d{8}-\d{4}/ })).toBeVisible()
  await expect(cashier.locator('.panel').first()).toContainText('150.000đ')

  await cashier.goto(`/cashier/payments/${code}`)
  await expect(cashier.getByText('Lượt đăng ký này đã có phiếu thu')).toBeVisible()

  await page.reload()
  await expect(page.getByRole('img', { name: /Mã QR/ })).toBeVisible()

  await checkin.goto(`/check-in/${eventId}`)
  await expect(checkin.getByText('0 / 1')).toBeVisible()
  await checkin.getByLabel('Mã vé').fill(code)
  await checkin.getByRole('button', { name: 'Check-in', exact: true }).click()
  await expect(checkin.locator('.scan-success')).toContainText(user.name)
  await expect(checkin.getByText('1 / 1')).toBeVisible()
  // Khung quét tự mở lại sau 3 giây.
  await expect(checkin.locator('.scan-result')).toHaveCount(0)

  await checkin.getByLabel('Mã vé').fill(code)
  await checkin.getByLabel('Mã vé').press('Enter')
  await expect(checkin.locator('.scan-warning')).toContainText('Vé đã check-in lúc')

  await expect(page.locator('.ticket-qr')).toHaveCount(0, { timeout: 15_000 })
  await expect(page.getByText(/Đã check-in lúc/)).toBeVisible()
})

test('hủy vé đã thu tiền: nhả chỗ cho danh sách chờ, hoàn tiền có phạt', async ({ browser }) => {
  const eventId = await publishEvent(admin, { title: `Hoàn tiền ${runId}`, price: 100000, capacity: 1 })
  const first = await registerAttendee(browser, 2)
  const second = await registerAttendee(browser, 3)

  const code = await registerFor(first.page, eventId)
  await registerFor(second.page, eventId, 'Vào danh sách chờ')
  await expect(second.page.getByText('Bạn đang ở vị trí 1 trong danh sách chờ').last()).toBeVisible()

  await cashier.goto(`/cashier/payments/${code}`)
  await cashier.getByRole('button', { name: 'Xác nhận đã thu' }).click()
  await expect(cashier.getByRole('heading', { name: /Phiếu thu/ })).toBeVisible()

  await first.page.reload()
  await first.page.getByRole('button', { name: 'Hủy vé' }).click()
  await first.page.getByLabel(/Lý do hủy/).fill('Trùng lịch học')
  await first.page.getByRole('button', { name: 'Xác nhận hủy' }).click()
  await expect(first.page.getByText('Đang chờ thu ngân xử lý hoàn tiền')).toBeVisible()

  await second.page.reload()
  await expect(second.page.getByText(/Thanh toán trước/).first()).toBeVisible()

  await cashier.goto('/cashier/refunds')
  await cashier.getByPlaceholder('Mã đăng ký, tên, email, số điện thoại').fill(code)
  await cashier.getByPlaceholder('Mã đăng ký, tên, email, số điện thoại').press('Enter')
  await cashier.getByRole('row', { name: new RegExp(code) }).getByRole('button', { name: 'Xử lý' }).click()
  await expect(cashier.getByText('Trùng lịch học')).toBeVisible()
  await cashier.getByLabel('Tiền phạt').fill('120000')
  await cashier.getByRole('button', { name: 'Xác nhận đã trả' }).click()
  await expect(cashier.getByText('Tiền phạt phải từ 0đ đến số tiền đã thu')).toBeVisible()
  await cashier.getByLabel('Tiền phạt').fill('30000')
  await expect(cashier.locator('.refund-total')).toContainText('70.000đ')
  await cashier.getByRole('button', { name: 'Xác nhận đã trả' }).click()
  await expect(cashier.getByText('Nhập lý do khi có tiền phạt')).toBeVisible()
  await cashier.getByLabel('Lý do phạt').fill('Hủy sát giờ')
  await cashier.getByRole('button', { name: 'Xác nhận đã trả' }).click()
  await expect(cashier.getByRole('heading', { name: /Phiếu chi PC-\d{8}-\d{4}/ })).toBeVisible()

  await cashier.goto(`/ledger?eventId=${eventId}`)
  const totals = cashier.getByRole('region', { name: 'Tổng theo bộ lọc' })
  await expect(totals).toContainText('100.000đ')
  await expect(totals).toContainText('70.000đ')
  await expect(totals).toContainText('30.000đ')

  await first.page.reload()
  await expect(first.page.getByText('30.000đ (Hủy sát giờ)')).toBeVisible()
})

test('Admin hủy sự kiện: hoàn đủ, tiền phạt bị khóa', async ({ browser }) => {
  const title = `Sự kiện bị hủy ${runId}`
  const eventId = await publishEvent(admin, { title, price: 80000 })
  const paid = await registerAttendee(browser, 4)
  const pending = await registerAttendee(browser, 5)
  const code = await registerFor(paid.page, eventId)
  await registerFor(pending.page, eventId)
  await cashier.goto(`/cashier/payments/${code}`)
  await cashier.getByRole('button', { name: 'Xác nhận đã thu' }).click()
  await expect(cashier.getByRole('heading', { name: /Phiếu thu/ })).toBeVisible()

  await admin.goto(`/admin/events/${eventId}`)
  await expect(admin.getByLabel('Giá vé')).toBeDisabled()
  await admin.getByRole('button', { name: 'Hủy sự kiện' }).click()
  const dialog = admin.getByRole('dialog')
  await expect(dialog).toContainText('1 vé đã thu tiền')
  await expect(dialog).toContainText('80.000đ')
  await dialog.getByLabel('Lý do hủy').fill('Diễn giả bận đột xuất')
  await dialog.getByRole('button', { name: 'Xác nhận hủy sự kiện' }).click()
  await expect(admin.getByText(/1 vé chuyển sang chờ hoàn tiền/)).toBeVisible()

  await cashier.goto(`/cashier/refunds/${code}`)
  await expect(cashier.getByLabel('Tiền phạt')).toBeDisabled()
  await expect(cashier.locator('.refund-total')).toContainText('80.000đ')

  await pending.page.reload()
  await expect(pending.page.getByText(/Ban tổ chức đã hủy sự kiện/)).toBeVisible()

  await admin.goto(`/admin/events/${eventId}/registrations`)
  await admin.getByRole('button', { name: /Chờ hoàn tiền/ }).click()
  await expect(admin.getByRole('row', { name: new RegExp(code) })).toBeVisible()
  await expect(admin.getByText(pending.user.email)).toHaveCount(0)
  const download = admin.waitForEvent('download')
  await admin.getByRole('button', { name: 'Xuất Excel' }).click()
  expect((await download).suggestedFilename()).toMatch(/\.xlsx$/)
})
