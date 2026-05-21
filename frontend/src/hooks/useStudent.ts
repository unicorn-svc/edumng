import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { studentService, reviewService, instructorService } from '@/services/api/studentService'

export const STUDENT_KEYS = {
  list: (status?: string, courseId?: string, keyword?: string) =>
    ['students', status, courseId, keyword] as const,
  detail: (studentId: string) => ['student', studentId] as const,
  reviews: (courseId: string, sentiment?: string) =>
    ['reviews', courseId, sentiment] as const,
  reviewSummary: (courseId: string) => ['reviewSummary', courseId] as const,
  instructorSettings: (instructorId: string) => ['instructorSettings', instructorId] as const,
}

export function useStudentList(params?: { status?: string; courseId?: string; keyword?: string }) {
  return useQuery({
    queryKey: STUDENT_KEYS.list(params?.status, params?.courseId, params?.keyword),
    queryFn: () => studentService.listStudents(params),
  })
}

export function useStudentDetail(studentId: string) {
  return useQuery({
    queryKey: STUDENT_KEYS.detail(studentId),
    queryFn: () => studentService.getStudent(studentId),
    enabled: !!studentId,
  })
}

export function useReviews(courseId: string, sentiment?: string) {
  return useQuery({
    queryKey: STUDENT_KEYS.reviews(courseId, sentiment),
    queryFn: () => reviewService.listReviews(courseId, sentiment),
    enabled: !!courseId,
  })
}

export function useReviewSummary(courseId: string) {
  return useQuery({
    queryKey: STUDENT_KEYS.reviewSummary(courseId),
    queryFn: () => reviewService.getReviewSummary(courseId),
    enabled: !!courseId,
  })
}

export function useGenerateSnsCopy(courseId: string) {
  return useMutation({
    mutationFn: (reviewIds: string[]) => reviewService.generateSnsCopy(courseId, reviewIds),
  })
}

export function useInstructorSettings(instructorId: string) {
  return useQuery({
    queryKey: STUDENT_KEYS.instructorSettings(instructorId),
    queryFn: () => instructorService.getSettings(instructorId),
    enabled: !!instructorId,
  })
}

export function useSaveTerms(instructorId: string) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (termsData: Record<string, unknown>) =>
      instructorService.saveTerms(instructorId, termsData),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: STUDENT_KEYS.instructorSettings(instructorId) })
    },
  })
}

export function useSaveEarlyBirdRatio(instructorId: string) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (ratio: number) => instructorService.saveEarlyBirdRatio(instructorId, ratio),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: STUDENT_KEYS.instructorSettings(instructorId) })
    },
  })
}
