import { apiClient } from './client'
import { getServiceBaseUrl } from './config'
import type { Student, StudentListResponse, Review, ReviewSummary, InstructorSettings } from '@/types/domain'

function enrollBase() {
  return getServiceBaseUrl('enroll')
}

function edumngBase() {
  return getServiceBaseUrl('edumng')
}

export const studentService = {
  listStudents: async (params?: {
    status?: string
    courseId?: string
    keyword?: string
  }): Promise<StudentListResponse> => {
    const res = await apiClient.get(`${enrollBase()}/students`, { params })
    return res.data
  },

  getStudent: async (studentId: string): Promise<Student> => {
    const res = await apiClient.get(`${enrollBase()}/students/${studentId}`)
    return res.data
  },
}

export const reviewService = {
  listReviews: async (courseId: string, sentiment?: string): Promise<Review[]> => {
    const res = await apiClient.get(`${edumngBase()}/reviews`, {
      params: { courseId, ...(sentiment ? { sentiment } : {}) },
    })
    return res.data
  },

  getReviewSummary: async (courseId: string): Promise<ReviewSummary> => {
    const res = await apiClient.get(`${edumngBase()}/reviews/summary`, {
      params: { courseId },
    })
    return res.data
  },

  generateSnsCopy: async (courseId: string, reviewIds: string[]): Promise<{ copies: { tone: string; text: string }[] }> => {
    const res = await apiClient.post(`${edumngBase()}/reviews/sns-copy`, {
      courseId,
      reviewIds,
    })
    return res.data
  },
}

export const instructorService = {
  getSettings: async (instructorId: string): Promise<InstructorSettings> => {
    const res = await apiClient.get(`${edumngBase()}/instructors/${instructorId}/settings`)
    return res.data
  },

  saveTerms: async (instructorId: string, termsData: Record<string, unknown>): Promise<{ version: string }> => {
    const res = await apiClient.put(`${edumngBase()}/instructors/${instructorId}/terms`, termsData)
    return res.data
  },

  saveEarlyBirdRatio: async (instructorId: string, ratio: number): Promise<void> => {
    await apiClient.put(`${edumngBase()}/instructors/${instructorId}/early-bird`, { ratio })
  },
}
