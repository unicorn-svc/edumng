import { useState } from 'react'
import Link from 'next/link'
import { MainLayout } from '@/components/layout/MainLayout'
import { StatusBadge } from '@/components/ui/Badge'
import { useStudentList } from '@/hooks/useStudent'
import type { Student } from '@/types/domain'

const STATUS_FILTER_VALUES: { label: string; value: string | undefined }[] = [
  { label: '전체', value: undefined },
  { label: '수강중', value: 'progress' },
  { label: '수료', value: 'completed' },
  { label: '재구매 가능', value: 'repurchase' },
  { label: '환불', value: 'refund' },
]

function StudentExtra({ student }: { student: Student }) {
  if (student.status === 'completed') {
    return <div className="meta">출석 4/4 (100%) · 재구매 가능 · 후기 작성 {student.hasReview ? '✓' : ''}</div>
  }
  if (student.status === 'progress') {
    return (
      <div className="meta">
        출석 {student.attendance?.filter(a => a === 1).length ?? 0}/{(student.attendance?.length ?? 0)} · 결석 {student.absentCount ?? 0}회
      </div>
    )
  }
  if (student.status === 'refund') {
    return <div className="meta">D-{student.refundDayLeft} 청약철회 가능</div>
  }
  if (student.status === 'pending-payment') {
    return <div className="meta">{student.paymentMatchHint}</div>
  }
  return null
}

export default function StudentsPage() {
  const [activeStatus, setActiveStatus] = useState<string | undefined>(undefined)
  const [keyword, setKeyword] = useState('')
  const { data, isLoading } = useStudentList({ status: activeStatus, keyword: keyword || undefined })
  const { data: allData } = useStudentList({})
  const students = data?.items ?? []

  const counts: Record<string, number> = {
    total: allData?.total ?? 0,
    progress: allData?.items?.filter(s => s.status === 'progress').length ?? 0,
    completed: allData?.items?.filter(s => s.status === 'completed').length ?? 0,
    repurchase: allData?.items?.filter(s => s.status === 'repurchase').length ?? 0,
    refund: allData?.items?.filter(s => s.status === 'refund').length ?? 0,
  }

  const STATUS_FILTERS = STATUS_FILTER_VALUES.map(f => ({
    ...f,
    label: `${f.label} ${counts[f.value ?? 'total'] ?? 0}`,
  }))

  return (
    <MainLayout>
      <section className="page-section">
        <h1 className="page-title">수강생</h1>
        <div className="form-group">
          <input
            className="input"
            type="search"
            placeholder="🔍 이름·이메일·연락처 검색"
            aria-label="수강생 검색"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
          />
        </div>
        <div className="chip-row" role="tablist" aria-label="수강생 상태 필터">
          {STATUS_FILTERS.map((f) => (
            <button
              key={f.value ?? 'all'}
              className={`chip ${activeStatus === f.value ? 'active' : ''}`}
              onClick={() => setActiveStatus(f.value)}
            >
              {f.label}
            </button>
          ))}
        </div>
        <div className="meta" style={{ marginBottom: 12 }}>⌄ 필터: 강좌 전체 · 기수 전체</div>

        {isLoading ? (
          <div className="meta" style={{ padding: 16, textAlign: 'center' }}>불러오는 중…</div>
        ) : (
          <ul aria-label="수강생 목록">
            {students.map((student) => (
              <li key={student.studentId} className="list-row" role="listitem">
                <span className="avatar">{student.avatar ?? student.name.charAt(0)}</span>
                <div className="row-body">
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center', justifyContent: 'space-between' }}>
                    <div className="row-title">
                      <Link href={`/students/${student.studentId}`}>{student.name}</Link>
                    </div>
                    <StatusBadge status={student.status} />
                  </div>
                  <div className="meta">{student.currentCourse}</div>
                  <StudentExtra student={student} />
                  {student.status === 'refund' && (
                    <div style={{ marginTop: 8 }}>
                      <Link href={`/students/${student.studentId}`} className="btn btn-secondary btn-sm">
                        환불 처리 →
                      </Link>
                    </div>
                  )}
                </div>
              </li>
            ))}
            {students.length === 0 && (
              <li className="meta" style={{ padding: 16, textAlign: 'center' }}>수강생이 없습니다</li>
            )}
          </ul>
        )}
      </section>
    </MainLayout>
  )
}
