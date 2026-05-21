// ── Course (edumng-svc) ────────────────────────────────────
export type CourseStatus = 'open' | 'progress' | 'done'

export interface CourseSession {
  sessionNo: number
  topic: string
  scheduledAt: string
  durationMin: number
  zoomJoinUrl?: string
}

export interface Course {
  courseId: string
  title: string
  status: CourseStatus
  capacity: number
  enrolledCount: number
  paidCount: number
  pendingCount: number
  cancelledCount: number
  price: number
  earlyBirdPrice?: number
  sessions: number
  durationHr: number
  startDate?: string
  endDate?: string
  recruitDeadline?: string
  dDay?: number
  currentSession?: number
  attendanceRate?: number
  completedCount?: number
  completionRate?: number
  reviewCount?: number
  repurchaseEstimate?: number
  publicUrl?: string
  instructorId?: string
}

export interface CourseListResponse {
  items: Course[]
  total: number
}

// ── Student (enroll-svc) ────────────────────────────────────
export type StudentStatus = 'completed' | 'progress' | 'refund' | 'pending-payment' | 'repurchase' | 'RESERVED' | 'CONFIRMED' | 'CANCELED' | 'WAITLISTED'

export interface AttendanceRecord {
  studentId?: string
  sessionNo: number
  status: 1 | 0 | 2 | null  // 출석 | 결석 | 지각 | 예정
  adjustedBy?: string
}

export interface Student {
  studentId: string
  name: string
  email: string
  phone?: string
  status: StudentStatus
  currentCourse?: string
  currentCourseId?: string
  paidCourse?: string
  paidAt?: string
  attendance?: (1 | 0 | 2 | null)[]
  absentCount?: number
  lastCompletedCourse?: string
  lastAttRate?: number
  hasReview?: boolean
  discordId?: string
  refundDayLeft?: number
  paymentMatchHint?: string
  avatar?: string
}

export interface StudentListResponse {
  items: Student[]
  total: number
}

// ── Attendance ──────────────────────────────────────────────
export interface AttendanceSession {
  courseId: string
  courseTitle: string
  sessionNo: number
  scheduledAt: string
  endAt: string
  elapsedMin?: number
  zoomAttendees: number
  present: number
  late: number
  absent: number
  records: AttendanceRecord[]
}

export interface AttendanceUpdateRequest {
  courseId: string
  sessionNo: number
  adjustments: { studentId: string; status: 0 | 1 | 2 }[]
}

// ── Review ──────────────────────────────────────────────────
export type ReviewSentiment = 'pos' | 'neu' | 'neg'

export interface Review {
  reviewId: string
  courseId: string
  studentName: string
  stars: number
  sentiment: ReviewSentiment
  body: string
  tags: string[]
  createdAt: string
  usedForSns?: boolean
}

export interface ReviewSummary {
  courseId: string
  totalCount: number
  avgStars: number
  posCount: number
  neuCount: number
  negCount: number
}

// ── Instructor / My ─────────────────────────────────────────
export interface InstructorProfile {
  profileId: string
  name: string
  nickname?: string
  role: 'owner' | 'guest'
  description?: string
  certifications?: string[]
  satisfactionScore?: number
  satisfactionSource?: string
  quotes?: { text: string; source: string }[]
}

export interface TermsVersion {
  version: string
  publishedAt: string
  affectedCourseCount: number
  status: 'published' | 'draft'
}

export interface InstructorSettings {
  instructorId: string
  name: string
  nickname: string
  email: string
  planName: string
  planExpiry: string
  earlyBirdRatio: number
  profiles: InstructorProfile[]
  termsVersions: TermsVersion[]
  aiUsageKrw: number
  aiLimitKrw: number
  referralCode: string
  referralCount: number
  referralRewardKrw: number
  businessName?: string
  representative?: string
  businessRegNo?: string
  ecommerceRegNo?: string
  address?: string
  contactPhone?: string
  contactEmail?: string
}

// ── Stats ───────────────────────────────────────────────────
export interface CohortLtv {
  generation: string
  ltv: number
  repurchaseCount: number
  inProgress?: boolean
}

export interface ChannelConversion {
  channel: string
  rate: number
}

export interface OperationIncident {
  label: string
  count: number
  level: 'success' | 'warning' | 'error'
}

export interface StatsOverview {
  instructorId: string
  periodLabel: string
  totalRevenue: number
  totalStudents: number
  repurchaseRate: number
  repurchaseCount: number
  referralCount: number
  referralRewardKrw: number
  revenueMomPct: number
  studentsMomDelta: number
  cohort: CohortLtv[]
  channels: ChannelConversion[]
  incidents: OperationIncident[]
}
