import { useQuery } from '@tanstack/react-query'
import { apiClient } from '@/services/api/client'
import { getServiceBaseUrl } from '@/services/api/config'

export interface ChannelStatItem {
  channel: string
  applied: number
  paid: number
}

export interface ChannelStatsResponse {
  courseId: string
  items: ChannelStatItem[]
}

export function useChannelStats(courseId: string) {
  return useQuery({
    queryKey: ['channelStats', courseId] as const,
    queryFn: async () => {
      const res = await apiClient.get<ChannelStatsResponse>(
        `${getServiceBaseUrl('enroll')}/courses/${courseId}/channels/stats`,
      )
      return res.data
    },
    enabled: !!courseId,
  })
}
