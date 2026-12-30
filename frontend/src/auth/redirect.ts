/** Chỉ nhận đường dẫn nội bộ, để link đăng nhập không đưa người dùng sang trang lạ. */
export function safeRedirect(target: string | null): string | null {
  if (!target || !target.startsWith('/') || target.startsWith('//') || target.includes('\\')) return null
  return target
}
