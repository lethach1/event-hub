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

export interface ApiError {
  code?: string
  message: string
  status?: number
}
