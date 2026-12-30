import { expect, it } from 'vitest'
import { safeRedirect } from './redirect'

it('giữ đường dẫn nội bộ', () => {
  expect(safeRedirect('/events/3?x=1')).toBe('/events/3?x=1')
})

it.each([null, '', 'https://evil.test', '//evil.test', '/\\evil.test', 'javascript:alert(1)'])('bỏ %s', (target) => {
  expect(safeRedirect(target)).toBeNull()
})
