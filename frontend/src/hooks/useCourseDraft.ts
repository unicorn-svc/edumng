import { useMutation, useQuery } from '@tanstack/react-query'
import { apiClient } from '@/services/api/client'
import { getServiceBaseUrl } from '@/services/api/config'

export interface CourseDraftRecord {
  draftId: string
  payload: Record<string, unknown>
  savedAt: string
}

export function useSaveCourseDraft() {
  return useMutation({
    mutationFn: async (payload: Record<string, unknown>) => {
      const res = await apiClient.post<CourseDraftRecord>(
        `${getServiceBaseUrl('edumng')}/courses/drafts`,
        payload,
      )
      return res.data
    },
  })
}

export function useCourseDraft(draftId: string) {
  return useQuery({
    queryKey: ['courseDraft', draftId] as const,
    queryFn: async () => {
      const res = await apiClient.get<CourseDraftRecord>(
        `${getServiceBaseUrl('edumng')}/courses/drafts/${draftId}`,
      )
      return res.data
    },
    enabled: !!draftId,
  })
}
