import { apiClient } from './client'
import { getServiceBaseUrl } from './config'

function base() {
  return getServiceBaseUrl('ai')
}

export interface AiUsageResponse {
  instructorId: string
  month: string
  requestCount: number
  tokenUsage: {
    input_tokens: number
    output_tokens: number
  }
  estimatedCostKrw: number
  limitExceeded: boolean
}

export const aiService = {
  getAiUsage: async (instructorId: string, month?: string): Promise<AiUsageResponse> => {
    const res = await apiClient.get(`${base()}/internal/usage/${instructorId}`, {
      params: month ? { month } : {},
    })
    return res.data
  },
}
