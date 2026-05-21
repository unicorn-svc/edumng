import { apiClient } from './client'
import { getServiceBaseUrl } from './config'
import type { Course, CourseListResponse, AttendanceSession, AttendanceUpdateRequest, StatsOverview } from '@/types/domain'

function edumngBase() {
  return getServiceBaseUrl('edumng')
}

export const courseService = {
  listCourses: async (status?: string): Promise<CourseListResponse> => {
    const res = await apiClient.get(`${edumngBase()}/courses`, {
      params: status ? { status } : {},
    })
    return res.data
  },

  getCourse: async (courseId: string): Promise<Course> => {
    const res = await apiClient.get(`${edumngBase()}/courses/${courseId}`)
    return res.data
  },

  getAttendanceSession: async (courseId: string, sessionNo: number): Promise<AttendanceSession> => {
    const res = await apiClient.get(
      `${edumngBase()}/courses/${courseId}/sessions/${sessionNo}/attendance`,
    )
    return res.data
  },

  updateAttendance: async (req: AttendanceUpdateRequest): Promise<void> => {
    await apiClient.put(
      `${edumngBase()}/courses/${req.courseId}/sessions/${req.sessionNo}/attendance`,
      { adjustments: req.adjustments },
    )
  },

  getStats: async (instructorId: string, period?: string, courseId?: string): Promise<StatsOverview> => {
    const res = await apiClient.get(`${edumngBase()}/cockpit/stats`, {
      params: {
        instructorId,
        ...(period ? { period } : {}),
        ...(courseId ? { courseId } : {}),
      },
    })
    return res.data
  },
}
