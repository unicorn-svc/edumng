import { useState } from 'react'
import Link from 'next/link'
import { MainLayout } from '@/components/layout/MainLayout'
import { StatusBadge } from '@/components/ui/Badge'
import { useCourseList } from '@/hooks/useCourse'
import type { Course } from '@/types/domain'

const STATUS_FILTERS = [
  { label: '전체', value: undefined },
  { label: '모집중', value: 'open' },
  { label: '진행', value: 'progress' },
  { label: '종료', value: 'done' },
]

function CourseBody({ course }: { course: Course }) {
  if (course.status === 'open') {
    return (
      <>
        <div className="meta">
          {course.sessions}회차 · {(course.price ?? 0).toLocaleString()}원 · {course.enrolledCount}/{course.capacity}명
        </div>
        <div className="meta" style={{ marginTop: 6 }}>
          입금완료 {course.paidCount} · 대기 {course.pendingCount} · 취소 {course.cancelledCount}
        </div>
        {course.dDay != null && <div className="meta">D-{course.dDay} 마감</div>}
      </>
    )
  }
  if (course.status === 'progress') {
    return (
      <div className="meta">
        {course.currentSession}/{course.sessions}회차 · 출석률 {course.attendanceRate}%
      </div>
    )
  }
  return (
    <div className="meta">
      수료율 {course.completionRate}% · 후기 {course.reviewCount}건 · 재구매 추정 {course.repurchaseEstimate}명
    </div>
  )
}

export default function CoursesPage() {
  const [activeStatus, setActiveStatus] = useState<string | undefined>(undefined)
  const { data, isLoading } = useCourseList(activeStatus)
  const courses = data?.items ?? []
  const total = data?.total ?? 0

  return (
    <MainLayout>
      <section className="page-section">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
          <h1 className="page-title">강의</h1>
          <Link href="/courses/create" className="btn btn-primary btn-sm">+ 새 강의</Link>
        </div>

        <div className="chip-row" role="tablist" aria-label="강의 상태 필터">
          {STATUS_FILTERS.map((f) => (
            <button
              key={f.label}
              className={`chip ${activeStatus === f.value ? 'active' : ''}`}
              role="tab"
              aria-selected={activeStatus === f.value}
              onClick={() => setActiveStatus(f.value)}
            >
              {f.label} {f.value === undefined ? total : ''}
            </button>
          ))}
        </div>

        {isLoading ? (
          <div className="meta" style={{ padding: 16, textAlign: 'center' }}>불러오는 중…</div>
        ) : (
          <ul aria-label="강의 목록">
            {courses.map((course) => (
              <li key={course.courseId} className="list-row" role="listitem">
                <div className="row-body">
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 4 }}>
                    <StatusBadge status={course.status} />
                  </div>
                  <div className="row-title">
                    <Link href={`/courses/${course.courseId}`}>{course.title}</Link>
                  </div>
                  <CourseBody course={course} />
                </div>
              </li>
            ))}
            {courses.length === 0 && (
              <li className="meta" style={{ padding: 16, textAlign: 'center' }}>강의가 없습니다</li>
            )}
          </ul>
        )}
      </section>
    </MainLayout>
  )
}
