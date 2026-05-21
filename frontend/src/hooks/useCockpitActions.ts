import { useQuery } from '@tanstack/react-query'
import { apiClient } from '@/services/api/client'
import { getServiceBaseUrl } from '@/services/api/config'

export interface CockpitActionItem {
  type: string
  title: string
  meta: string
  severity: 'error' | 'warning' | 'info' | 'success'
  ctaLabel?: string
  ctaHref?: string
  count: number
  courseId?: string
}

export interface CockpitActionResponse {
  totalCount: number
  items: CockpitActionItem[]
}

export function useCockpitActions(instructorId: string) {
  return useQuery({
    queryKey: ['cockpitActions', instructorId] as const,
    queryFn: async () => {
      const res = await apiClient.get<CockpitActionResponse>(
        `${getServiceBaseUrl('edumng')}/cockpit/actions`,
        { params: { instructorId } },
      )
      return res.data
    },
    enabled: !!instructorId,
    refetchInterval: 30_000,
  })
}
