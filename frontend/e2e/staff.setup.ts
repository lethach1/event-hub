import { test as setup } from '@playwright/test'
import { accounts, login, stateFile } from './helpers'

for (const role of ['admin', 'cashier', 'checkin'] as const) {
  setup(`đăng nhập ${role}`, async ({ page }) => {
    await login(page, accounts[role])
    await page.context().storageState({ path: stateFile(role) })
  })
}
