import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { edumngService, CreateCourseRequest } from '@/services/api/edumngService'
import { aiService } from '@/services/api/aiService'
import { useAuth } from '@/hooks/useAuth'

export const EDUMNG_KEYS = {
  cockpit: (instructorId: string, courseId?: string) =>
    ['cockpit', instructorId, courseId] as const,
  saga: (sagaId: string) => ['saga', sagaId] as const,
  aiUsage: (instructorId: string, month?: string) => ['aiUsage', instructorId, month] as const,
}

export function useCockpitSummary(instructorId: string, courseId?: string) {
  return useQuery({
    queryKey: EDUMNG_KEYS.cockpit(instructorId, courseId),
    queryFn: () => edumngService.getCockpitSummary(instructorId, courseId),
    enabled: !!instructorId,
    refetchInterval: 30_000,
  })
}

export function useCreateCourse() {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (req: CreateCourseRequest) => edumngService.createCourse(req),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['cockpit'] })
    },
  })
}

export function useSagaStatus(sagaId: string) {
  return useQuery({
    queryKey: EDUMNG_KEYS.saga(sagaId),
    queryFn: () => edumngService.getSagaStatus(sagaId),
    enabled: !!sagaId,
  })
}

export function useRetrySaga() {
  const { instructorId } = useAuth()
  return useMutation({
    mutationFn: (sagaId: string) =>
      edumngService.retrySaga(sagaId, instructorId ?? ''),
  })
}

export function useAiUsage(instructorId: string, month?: string) {
  return useQuery({
    queryKey: EDUMNG_KEYS.aiUsage(instructorId, month),
    queryFn: () => aiService.getAiUsage(instructorId, month),
    enabled: !!instructorId,
  })
}
