import { apiClient } from './client'
import { getServiceBaseUrl } from './config'

function base() {
  return getServiceBaseUrl('enroll')
}

export interface SubmitEnrollmentRequest {
  courseId: string
  studentName: string
  studentEmail: string
  phone?: string
  depositorName: string
  birthYear?: number
  referralChannel?: string
  discordId?: string
  agreements: {
    privacyRequired: boolean
    refundPolicy: boolean
    liveRecording: boolean
    marketing?: boolean
  }
}

export interface PaymentGuide {
  bankName: string
  accountNumberMasked: string
  depositorName: string
  amount: number
  dueAt: string
}

export interface SubmitEnrollmentResponse {
  enrollmentId: string
  status: 'RESERVED' | 'WAITLISTED'
  paymentGuide: PaymentGuide
}

export interface EnrollmentSummaryResponse {
  courseId: string
  reservedCount: number
  confirmedCount: number
  waitlistCount: number
  unmatchedPaymentCount: number
  conflictPaymentCount: number
  lastUpdatedAt: string
}

export interface PaymentMatch {
  matchId: string
  enrollmentId: string
  studentName: string
  depositorName: string
  amount: number
  confidence: number
  reason: string
  status: 'MATCHED' | 'CONFLICT' | 'CONFIRMED'
}

export interface PaymentMatchListResponse {
  items: PaymentMatch[]
}

export interface ConfirmPaymentResponse {
  matchId: string
  enrollmentId: string
  status: 'CONFIRMED'
  receiptQueued: boolean
  confirmedAt: string
}

export interface RefundResponse {
  refundId: string
  status: 'ACCEPTED' | 'REJECTED'
  refundableAmount: number
  policyReason: string
}

export interface StudentProfileResponse {
  studentId: string
  name: string
  email: string
  totalEnrollments: number
  completedCourses: number
  segments: string[]
}

export const enrollService = {
  submitEnrollment: async (req: SubmitEnrollmentRequest): Promise<SubmitEnrollmentResponse> => {
    const res = await apiClient.post(`${base()}/enrollments`, req)
    return res.data
  },

  getEnrollmentSummary: async (courseId: string): Promise<EnrollmentSummaryResponse> => {
    const res = await apiClient.get(`${base()}/courses/${courseId}/enrollment-summary`)
    return res.data
  },

  listPaymentMatches: async (courseId: string, status?: string): Promise<PaymentMatchListResponse> => {
    const res = await apiClient.get(`${base()}/payments/matches`, {
      params: { courseId, ...(status ? { status } : {}) },
    })
    return res.data
  },

  confirmPaymentMatch: async (matchId: string, instructorId: string): Promise<ConfirmPaymentResponse> => {
    const res = await apiClient.post(`${base()}/payments/matches/${matchId}/confirm`, {
      instructorId,
      idempotencyKey: `confirm-${matchId}-${Date.now()}`,
    })
    return res.data
  },

  confirmAllPaymentMatches: async (matchIds: string[], instructorId: string): Promise<ConfirmPaymentResponse[]> => {
    return Promise.all(matchIds.map((id) => enrollService.confirmPaymentMatch(id, instructorId)))
  },

  requestRefund: async (
    enrollmentId: string,
    requesterType: 'STUDENT' | 'INSTRUCTOR',
    reasonCode: string,
    reasonText?: string,
  ): Promise<RefundResponse> => {
    const res = await apiClient.post(`${base()}/refunds`, {
      enrollmentId,
      requesterType,
      reasonCode,
      reasonText,
    })
    return res.data
  },

  getStudentProfile: async (studentId: string): Promise<StudentProfileResponse> => {
    const res = await apiClient.get(`${base()}/students/${studentId}/profile`)
    return res.data
  },
}
