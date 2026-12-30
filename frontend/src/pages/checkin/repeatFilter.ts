/**
 * Bỏ qua mã mà camera vẫn đang nhìn thấy, để vé vừa check-in không bị quét lại và báo "đã check-in".
 * Mã được nhận lại sau khi rời khung hình đủ `windowMs`.
 */
export function createRepeatFilter(windowMs: number) {
  let last: { value: string; seenAt: number } | null = null
  return {
    isRepeat(value: string, now: number): boolean {
      const repeat = last?.value === value && now - last.seenAt < windowMs
      last = { value, seenAt: now }
      return repeat
    },
    reset() {
      last = null
    },
  }
}
