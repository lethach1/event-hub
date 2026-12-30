import { expect, test } from '@playwright/test'
import { accounts, login, runId, session } from './helpers'

test('danh mục không trùng tên; khóa tài khoản nội bộ có hiệu lực ngay', async ({ browser }) => {
  const admin = await session(browser, 'admin')
  await admin.goto('/admin/categories')
  const add = async (name: string) => {
    await admin.getByRole('button', { name: 'Thêm danh mục' }).click()
    await admin.getByLabel('Tên danh mục').fill(name)
    await admin.getByRole('dialog').getByRole('button', { name: 'Lưu' }).click()
  }
  const cat = `E2E danh mục ${runId}`
  await add(cat)
  await expect(admin.getByRole('row', { name: new RegExp(cat) })).toBeVisible()
  await add(cat)
  await expect(admin.getByRole('dialog').locator('.ant-form-item-explain-error')).toBeVisible()
  await admin.keyboard.press('Escape')
  await expect(admin.getByRole('dialog')).toHaveCount(0)
  await admin.getByRole('row', { name: new RegExp(cat) }).getByRole('button', { name: 'Xóa' }).click()
  await admin.locator('.ant-popconfirm').getByRole('button', { name: 'Xóa' }).click()
  await expect(admin.getByRole('row', { name: new RegExp(cat) })).toHaveCount(0)

  await admin.goto('/admin/users')
  const email = `e2e-staff${runId}@example.test`
  await admin.getByRole('button', { name: 'Tạo tài khoản nội bộ' }).click()
  const dlg = admin.getByRole('dialog')
  await dlg.getByLabel('Họ tên').fill('Thu ngân UAT')
  await dlg.getByLabel('Email').fill(email)
  await dlg.getByLabel('Số điện thoại').fill('0912345678')
  await dlg.getByLabel('Mật khẩu ban đầu').fill('ThuNgan123')
  await dlg.getByRole('button', { name: 'Tạo tài khoản' }).click()
  await expect(dlg).toHaveCount(0)
  const staff = await (await browser.newContext()).newPage()
  await login(staff, { email, password: 'ThuNgan123' })
  await expect(staff).toHaveURL(/cashier/)
  await admin.goto(`/admin/users?q=${encodeURIComponent(email)}`)
  await admin.getByRole('button', { name: 'Khóa', exact: true }).click()
  await admin.locator('.ant-popconfirm').getByRole('button', { name: 'Khóa', exact: true }).click()
  await expect(admin.getByRole('table').getByText('Đã khóa')).toBeVisible()
  await staff.goto('/cashier')
  await expect(staff).toHaveURL(/login/)
  await admin.goto(`/admin/users?q=${encodeURIComponent(accounts.admin.email)}`)
  await expect(admin.getByRole('row', { name: /admin@eventhub/ })).toBeVisible()
  await expect(admin.getByRole('button', { name: 'Khóa', exact: true })).toHaveCount(0)
})
