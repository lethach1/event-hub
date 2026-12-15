import { apiGet } from './http'
import type { Category } from '../types/event'

export const categoriesApi = {
  list: () => apiGet<Category[]>('/categories'),
}
