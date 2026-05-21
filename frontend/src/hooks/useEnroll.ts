import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import {
  enrollService,
  SubmitEnrollmentRequest,
} from '@/services/api/enrollService'
import { useAuth } from '@/hooks/useAuth'

export const ENROLL_KEYS = {
  summary: (courseId: string) => ['enrollmentSummary', courseId] as const,
  paymentMatches: (courseId: string) => ['paymentMatches', courseId] as const,
  studentProfile: (studentId: string) => ['studentProfile', studentId] as const,
}

export function useEnrollmentSummary(courseId: string) {
  return useQuery({
    queryKey: ENROLL_KEYS.summary(courseId),
    queryFn: () => enrollService.getEnrollmentSummary(courseId),
    enabled: !!courseId,
  })
}

export function usePaymentMatches(courseId: string) {
  return useQuery({
    queryKey: ENROLL_KEYS.paymentMatches(courseId),
    queryFn: () => enrollService.listPaymentMatches(courseId),
    enabled: !!courseId,
  })
}

export function useConfirmPaymentMatch(courseId: string) {
  const qc = useQueryClient()
  const { instructorId } = useAuth()
  return useMutation({
    mutationFn: (matchId: string) =>
      enrollService.confirmPaymentMatch(matchId, instructorId ?? ''),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ENROLL_KEYS.paymentMatches(courseId) })
      qc.invalidateQueries({ queryKey: ENROLL_KEYS.summary(courseId) })
    },
  })
}

export function useConfirmAllPaymentMatches(courseId: string) {
  const qc = useQueryClient()
  const { instructorId } = useAuth()
  return useMutation({
    mutationFn: (matchIds: string[]) =>
      enrollService.confirmAllPaymentMatches(matchIds, instructorId ?? ''),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ENROLL_KEYS.paymentMatches(courseId) })
      qc.invalidateQueries({ queryKey: ENROLL_KEYS.summary(courseId) })
    },
  })
}

export function useSubmitEnrollment() {
  return useMutation({
    mutationFn: (req: SubmitEnrollmentRequest) => enrollService.submitEnrollment(req),
  })
}

export function useRequestRefund(courseId: string) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: ({
      enrollmentId,
      requesterType,
      reasonCode,
      reasonText,
    }: {
      enrollmentId: string
      requesterType: 'STUDENT' | 'INSTRUCTOR'
      reasonCode: string
      reasonText?: string
    }) => enrollService.requestRefund(enrollmentId, requesterType, reasonCode, reasonText),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ENROLL_KEYS.summary(courseId) })
    },
  })
}

export function useStudentProfile(studentId: string) {
  return useQuery({
    queryKey: ENROLL_KEYS.studentProfile(studentId),
    queryFn: () => enrollService.getStudentProfile(studentId),
    enabled: !!studentId,
  })
}
