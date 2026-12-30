export type ScanTone = 'success' | 'warning' | 'error'

const WARNING_CODES = new Set(['MSG-32', 'MSG-33', 'MSG-34', 'MSG-36'])

/** Màu kết quả quét theo bảng UC-16; mã lạ coi là lỗi để nhân viên không cho khách vào nhầm. */
export function scanTone(code: string | undefined): ScanTone {
  if (code === 'MSG-37') return 'success'
  return code && WARNING_CODES.has(code) ? 'warning' : 'error'
}
