import { chromium, expect, test, type Page } from '@playwright/test'
import { writeFileSync } from 'node:fs'
import { publishEvent, registerAttendee, registerFor, runId, session, stateFile } from './helpers'

const WIDTH = 640
const HEIGHT = 480

/** Quay lại đúng mã QR đang hiện trên vé thành video Y4M để trình duyệt dùng làm camera. */
async function recordQr(ticketPage: Page, file: string) {
  const png = (await ticketPage.getByRole('img', { name: /Mã QR/ }).screenshot()).toString('base64')
  const luma = await ticketPage.evaluate(
    async ([data, width, height]) => {
      const image = new Image()
      image.src = `data:image/png;base64,${data}`
      await image.decode()
      const canvas = document.createElement('canvas')
      canvas.width = width
      canvas.height = height
      const context = canvas.getContext('2d')!
      context.fillStyle = '#fff'
      context.fillRect(0, 0, width, height)
      const size = 260
      context.drawImage(image, (width - size) / 2, (height - size) / 2, size, size)
      const rgba = context.getImageData(0, 0, width, height).data
      return Array.from({ length: width * height }, (_, i) => rgba[i * 4])
    },
    [png, WIDTH, HEIGHT] as const,
  )
  const frame = Buffer.concat([Buffer.from('FRAME\n'), Buffer.from(luma), Buffer.alloc((WIDTH * HEIGHT) / 2, 128)])
  const header = Buffer.from(`YUV4MPEG2 W${WIDTH} H${HEIGHT} F10:1 Ip A1:1 C420jpeg\n`)
  writeFileSync(file, Buffer.concat([header, ...Array<Buffer>(5).fill(frame)]))
}

test('quét mã QR trên vé bằng camera, không gõ mã', async ({ browser, baseURL, channel }, testInfo) => {
  const admin = await session(browser, 'admin')
  const eventId = await publishEvent(admin, { title: `Quét camera ${runId}` })
  const { page, user } = await registerAttendee(browser, 9)
  await registerFor(page, eventId)
  const video = testInfo.outputPath('qr.y4m')
  await recordQr(page, video)

  const phone = await chromium.launch({
    channel,
    args: [
      '--use-fake-ui-for-media-stream',
      '--use-fake-device-for-media-stream',
      `--use-file-for-fake-video-capture=${video}`,
    ],
  })
  try {
    const context = await phone.newContext({
      baseURL,
      storageState: stateFile('checkin'),
      viewport: { width: 390, height: 844 },
    })
    const scanner = await context.newPage()
    await scanner.goto(`/check-in/${eventId}`)
    await expect(scanner.locator('.scan-success')).toContainText(user.name)
    await expect(scanner.getByText('1 / 1')).toBeVisible()
    await testInfo.attach('scan', { body: await scanner.screenshot(), contentType: 'image/png' })

    // Vé vẫn nằm trước camera: khung quét mở lại nhưng không báo trùng.
    await expect(scanner.locator('.scan-result')).toHaveCount(0)
    await scanner.waitForTimeout(3000)
    await expect(scanner.locator('.scan-result')).toHaveCount(0)
  } finally {
    await phone.close()
  }
})
