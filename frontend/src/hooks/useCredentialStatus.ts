import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { apiClient } from '@/services/api/client'
import { getServiceBaseUrl } from '@/services/api/config'

export interface CredentialItem {
  type: string
  label: string
  status: string
  detail: string
}

export interface CredentialStatusResponse {
  instructorId: string
  items: CredentialItem[]
}

const QUERY_KEY = (instructorId: string) => ['credentialStatus', instructorId] as const

export function useCredentialStatus(instructorId: string) {
  return useQuery({
    queryKey: QUERY_KEY(instructorId),
    queryFn: async () => {
      const res = await apiClient.get<CredentialStatusResponse>(
        `${getServiceBaseUrl('edumng')}/instructors/${instructorId}/credentials/status`,
      )
      return res.data
    },
    enabled: !!instructorId,
  })
}

export function useUpdateCredential(instructorId: string) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: async ({ type, connected }: { type: string; connected: boolean }) => {
      const res = await apiClient.put<CredentialItem>(
        `${getServiceBaseUrl('edumng')}/instructors/${instructorId}/credentials/${type}`,
        { connected },
      )
      return res.data
    },
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: QUERY_KEY(instructorId) })
    },
  })
}
