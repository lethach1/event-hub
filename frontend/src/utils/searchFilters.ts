import { useEffect } from 'react'
import { useSearchParams } from 'react-router-dom'

/** Bộ lọc và trang hiện tại giữ trên URL để chia sẻ, quay lại được. Đổi bộ lọc thì về trang đầu. */
export function useSearchFilters() {
  const [params, setParams] = useSearchParams()
  const page = Math.max(0, Math.trunc(Number(params.get('page'))) || 0)

  const setFilter = (patch: Record<string, string | number | boolean | null | undefined>) => {
    setParams((current) => {
      const next = new URLSearchParams(current)
      next.delete('page')
      for (const [key, value] of Object.entries(patch)) {
        if (value == null || value === '' || value === false) next.delete(key)
        else next.set(key, value === true ? '1' : String(value))
      }
      return next
    })
  }

  return {
    params,
    page,
    text: (key: string) => params.get(key) || undefined,
    id: (key: string) => Number(params.get(key)) || undefined,
    choice: <T extends string>(key: string, allowed: readonly T[]) =>
      allowed.find((value) => value === params.get(key)),
    setFilter,
    clear: () => setParams({}),
    /** Dùng cho phân trang của antd (đếm từ 1). */
    pagination: (total: number | undefined, pageSize: number) => ({
      current: page + 1,
      pageSize,
      total,
      showSizeChanger: false,
      hideOnSinglePage: true,
      onChange: (next: number) => setFilter({ page: next - 1 }),
    }),
  }
}

/** Trang đang xem không còn dòng nào (vừa xử lý hết, link cũ) thì về trang cuối còn dữ liệu. */
export function usePageInRange(
  { page, setFilter }: Pick<ReturnType<typeof useSearchFilters>, 'page' | 'setFilter'>,
  data: { page: number; totalPages: number } | undefined,
) {
  const last = data && data.page === page && page > 0 && page >= data.totalPages ? Math.max(0, data.totalPages - 1) : null
  useEffect(() => {
    if (last != null) setFilter({ page: last || undefined })
  })
}
