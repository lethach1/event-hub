import { expect, it } from 'vitest'
import { createRepeatFilter } from './repeatFilter'

it('bỏ qua mã còn trong khung hình, nhận lại sau khi rời khung', () => {
  const filter = createRepeatFilter(2000)
  expect(filter.isRepeat('A', 0)).toBe(false)
  for (let t = 125; t <= 6000; t += 125) expect(filter.isRepeat('A', t)).toBe(true)
  expect(filter.isRepeat('A', 8000)).toBe(false)
})

it('mã khác được nhận ngay, reset thì nhận lại mã cũ', () => {
  const filter = createRepeatFilter(2000)
  filter.isRepeat('A', 0)
  expect(filter.isRepeat('B', 100)).toBe(false)
  filter.reset()
  expect(filter.isRepeat('B', 200)).toBe(false)
})
