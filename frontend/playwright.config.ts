import { defineConfig, devices } from '@playwright/test'

/**
 * Chạy trên hệ thống thật (backend + MySQL có dữ liệu seed.sql), không giả lập API.
 * E2E_BASE_URL: địa chỉ frontend. E2E_CHANNEL: dùng trình duyệt có sẵn, vd "msedge" hoặc "chrome".
 */
export default defineConfig({
  testDir: './e2e',
  timeout: 45_000,
  expect: { timeout: 10_000 },
  workers: 2,
  reporter: [['list']],
  outputDir: './test-results',
  use: {
    ...devices['Desktop Chrome'],
    viewport: { width: 1280, height: 900 },
    locale: 'vi-VN',
    timezoneId: 'Asia/Ho_Chi_Minh',
    channel: process.env.E2E_CHANNEL,
    baseURL: process.env.E2E_BASE_URL ?? 'http://localhost:5173',
    screenshot: 'only-on-failure',
  },
  projects: [
    { name: 'setup', testMatch: /.*\.setup\.ts/ },
    { name: 'e2e', testMatch: /.*\.spec\.ts/, dependencies: ['setup'] },
  ],
})
