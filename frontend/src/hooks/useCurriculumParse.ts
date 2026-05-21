import { useMutation } from '@tanstack/react-query'
import { apiClient } from '@/services/api/client'
import { getServiceBaseUrl } from '@/services/api/config'

export interface ParsedSession {
  sessionNo: number
  topic: string
  learningGoal: string
  dayLabel?: string
  detail?: string
  practice?: string
  durationMin?: number
}

export interface ParsedBasicInfo {
  title?: string
  educationGoal?: string
  targetAudience?: string
  prerequisite?: string
  sessionCount?: number
  totalDurationHours?: number
  keywords?: string[]
}

export interface CurriculumParseResponse {
  fileId: string
  parseStatus: 'COMPLETED' | 'NEEDS_MANUAL_INPUT'
  basicInfo?: ParsedBasicInfo
  sessions: ParsedSession[]
  warnings: string[]
}

export function useCurriculumParse() {
  return useMutation({
    mutationFn: async (fileId: string) => {
      const res = await apiClient.post<CurriculumParseResponse>(
        `${getServiceBaseUrl('edumng')}/curriculum/parse-by-file`,
        null,
        { params: { fileId } },
      )
      return res.data
    },
  })
}
