import { useQuery } from '@tanstack/react-query'
import { settingsApi } from '../api/settings'

export function useOrganization() {
  return useQuery({ queryKey: ['organization'], queryFn: settingsApi.organization, staleTime: Infinity }).data
}
