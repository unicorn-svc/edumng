import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { courseService } from '@/services/api/courseService'
import type { AttendanceUpdateRequest } from '@/types/domain'

export const COURSE_KEYS = {
  list: (status?: string) => ['courses', status] as const,
  detail: (courseId: string) => ['course', courseId] as const,
  attendance: (courseId: string, sessionNo: number) =>
    ['attendance', courseId, sessionNo] as const,
  stats: (instructorId: string, period?: string, courseId?: string) =>
    ['stats', instructorId, period, courseId] as const,
}

export function useCourseList(status?: string) {
  return useQuery({
    queryKey: COURSE_KEYS.list(status),
    queryFn: () => courseService.listCourses(status),
  })
}

export function useCourseDetail(courseId: string) {
  return useQuery({
    queryKey: COURSE_KEYS.detail(courseId),
    queryFn: () => courseService.getCourse(courseId),
    enabled: !!courseId,
  })
}

export function useAttendanceSession(courseId: string, sessionNo: number) {
  return useQuery({
    queryKey: COURSE_KEYS.attendance(courseId, sessionNo),
    queryFn: () => courseService.getAttendanceSession(courseId, sessionNo),
    enabled: !!courseId && sessionNo > 0,
  })
}

export function useUpdateAttendance(courseId: string, sessionNo: number) {
  const qc = useQueryClient()
  return useMutation({
    mutationFn: (req: AttendanceUpdateRequest) => courseService.updateAttendance(req),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: COURSE_KEYS.attendance(courseId, sessionNo) })
      qc.invalidateQueries({ queryKey: COURSE_KEYS.detail(courseId) })
    },
  })
}

export function useStats(instructorId: string, period?: string, courseId?: string) {
  return useQuery({
    queryKey: COURSE_KEYS.stats(instructorId, period, courseId),
    queryFn: () => courseService.getStats(instructorId, period, courseId),
    enabled: !!instructorId,
  })
}
