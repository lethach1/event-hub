export interface ApiResponse<T> {
  success: boolean
  code?: string | null
  message?: string | null
  data: T
}

export interface PageResponse<T> {
  items: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface FieldError {
  field: string
  message: string
}

export interface ApiError {
  code?: string
  message: string
  status?: number
  fieldErrors?: FieldError[]
  /** Dữ liệu kèm theo lỗi, vd tên khách của vé bị từ chối khi check-in. */
  data?: unknown
}

/** Dữ liệu kèm câu thông báo SRS mục 13 do server trả về (vd MSG-13, MSG-23). */
export interface WithMessage<T> {
  data: T
  message?: string
}
