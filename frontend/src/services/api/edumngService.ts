import { apiClient } from './client'
import { getServiceBaseUrl } from './config'

function base() {
  return getServiceBaseUrl('edumng')
}

export interface CourseSessionInput {
  sessionNo: number
  startsAt: string
  endsAt: string
  topic?: string
}

export interface CreateCourseRequest {
  instructorId: string
  title: string
  capacity: number
  price: number
  selectedProfileId: string
  curriculumFileId: string
  sessions: CourseSessionInput[]
  completionPolicy?: {
    minAttendanceRate: number
    allowInstructorOverride: boolean
  }
}

export interface CreateCourseResponse {
  courseId: string
  publicUrl: string
  curriculumParseStatus: 'COMPLETED' | 'QUEUED'
  copyGenerationStatus: 'QUEUED' | 'COMPLETED'
  aiCopyRequestId: string
}

export interface CockpitCard {
  type: string
  title: string
  count: number
  severity: 'NORMAL' | 'WARNING' | 'CRITICAL'
  updatedAt: string
}

export interface CockpitSummaryResponse {
  instructorId: string
  courseId: string
  cards: CockpitCard[]
  stale: boolean
  lastSuccessfulAt: string
}

export interface SagaStep {
  stepName: string
  status: string
  retryCount: number
}

export interface SagaStatusResponse {
  sagaId: string
  status: 'RUNNING' | 'COMPLETED' | 'FAILED'
  steps: SagaStep[]
}

export const edumngService = {
  createCourse: async (req: CreateCourseRequest): Promise<CreateCourseResponse> => {
    const res = await apiClient.post(`${base()}/courses`, req)
    return res.data
  },

  getCockpitSummary: async (
    instructorId: string,
    courseId?: string,
  ): Promise<CockpitSummaryResponse> => {
    const res = await apiClient.get(`${base()}/cockpit/summary`, {
      params: { instructorId, ...(courseId ? { courseId } : {}) },
    })
    return res.data
  },

  getSagaStatus: async (sagaId: string): Promise<SagaStatusResponse> => {
    const res = await apiClient.get(`${base()}/sagas/${sagaId}`)
    return res.data
  },

  retrySaga: async (sagaId: string, instructorId: string): Promise<{ sagaId: string; status: string }> => {
    const res = await apiClient.post(`${base()}/sagas/${sagaId}/retry`, {
      requestedBy: instructorId,
      idempotencyKey: `retry-${sagaId}-${Date.now()}`,
    })
    return res.data
  },
}
