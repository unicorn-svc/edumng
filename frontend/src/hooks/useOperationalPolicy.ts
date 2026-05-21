import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api/client'
import { getServiceBaseUrl } from '@/services/api/config'

export interface OperationalPolicy {
  sessionDurationMin: number
  minSeatsToOpen: number
  refundPolicy: string
  paymentDeadlineDays: number
}

const POLICY_KEY = (instructorId: string) => ['operationalPolicy', instructorId] as const

export function useOperationalPolicy(instructorId: string) {
  return useQuery({
    queryKey: POLICY_KEY(instructorId),
    queryFn: async () => {
      const res = await apiClient.get<OperationalPolicy>(
        `${getServiceBaseUrl('edumng')}/instructors/${instructorId}/operational-policy`,
      )
      return res.data
    },
    enabled: !!instructorId,
  })
}

export function useSaveOperationalPolicy(instructorId: string) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: async (policy: OperationalPolicy) => {
      const res = await apiClient.put<OperationalPolicy>(
        `${getServiceBaseUrl('edumng')}/instructors/${instructorId}/operational-policy`,
        policy,
      )
      return res.data
    },
    onSuccess: () => qc.invalidateQueries({ queryKey: POLICY_KEY(instructorId) }),
  })
}
