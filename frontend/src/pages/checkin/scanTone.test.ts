import { expect, it } from 'vitest'
import { scanTone } from './scanTone'

it.each([
  ['MSG-30', 'error'],
  ['MSG-31', 'error'],
  ['MSG-32', 'warning'],
  ['MSG-33', 'warning'],
  ['MSG-34', 'warning'],
  ['MSG-35', 'error'],
  ['MSG-36', 'warning'],
  ['MSG-37', 'success'],
  [undefined, 'error'],
] as const)('%s hiển thị màu %s (UC-16)', (code, tone) => {
  expect(scanTone(code)).toBe(tone)
})
