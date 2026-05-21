import { useState } from 'react'
import { useRouter } from 'next/router'
import { MainLayout } from '@/components/layout/MainLayout'
import { useAttendanceSession, useUpdateAttendance, useCourseList } from '@/hooks/useCourse'
import { useToast } from '@/store/toastStore'

const DEFAULT_SESSION = 2

type AttStatus = 0 | 1 | 2

function AttCell({ status, sessionNo }: { status: 1 | 0 | 2 | null; sessionNo: number }) {
  let cls = 'att-cell att-upcoming'
  let symbol = '○'
  let label = '예정'
  if (status === 1) { cls = 'att-cell att-present'; symbol = '✓'; label = '출석' }
  else if (status === 0) { cls = 'att-cell att-absent'; symbol = '✗'; label = '결석' }
  else if (status === 2) { cls = 'att-cell att-late'; symbol = '△'; label = '지각' }
  return (
    <div className={cls}>
      <span className="symbol">{symbol}</span>
      {sessionNo}회 <div style={{ fontSize: 10 }}>{label}</div>
    </div>
  )
}

interface AdjustmentMap {
  [studentId: string]: AttStatus
}

export default function AttendancePage() {
  const router = useRouter()
  const toast = useToast()
  const [sessionNo, setSessionNo] = useState(DEFAULT_SESSION)
  const [adjustments, setAdjustments] = useState<AdjustmentMap>({})

  const { data: courseList } = useCourseList()
  const currentCourseId =
    courseList?.items?.find((c) => c.status === 'progress')?.courseId
    ?? courseList?.items?.[0]?.courseId
    ?? ''
  const { data: session, isLoading } = useAttendanceSession(currentCourseId, sessionNo)
  const updateAttendance = useUpdateAttendance(currentCourseId, sessionNo)

  const absentRecords = session?.records?.filter((r) => r.status === 0) ?? []
  const lateRecords = session?.records?.filter((r) => r.status === 2) ?? [] // ALLOW: API 응답에서 파생

  function setAdjust(studentId: string, status: AttStatus) {
    setAdjustments((prev) => ({ ...prev, [studentId]: status }))
    toast(status === 1 ? `${studentId} 출석 인정` : status === 2 ? '지각 유지' : '결석 처리')
  }

  function handleConfirm() {
    const adjList = Object.entries(adjustments).map(([studentId, status]) => ({
      studentId,
      status,
    }))
    updateAttendance.mutate(
      { courseId: currentCourseId, sessionNo, adjustments: adjList },
      {
        onSuccess: () => {
          toast('출결 확정 · 결석자 녹화본 발송됨')
          setAdjustments({})
        },
        onError: () => toast('출결 저장에 실패했습니다'),
      }
    )
  }

  // 지각 기록은 API 응답의 lateRecords에서 파생 (status === 2)
  const lateAdjustList = lateRecords.map((r) => ({
    studentId: r.studentId ?? r.adjustedBy ?? `stu_${Math.random().toString(36).slice(2, 7)}`,
    name: r.adjustedBy ?? '수강생',
    lateMin: 0,
  }))

  return (
    <MainLayout>
      <section className="page-section">
        <button className="btn-text" onClick={() => router.back()}>← 뒤로</button>
        <h1 className="page-title">{sessionNo}회차 출결 체크</h1>

        {isLoading ? (
          <div className="meta" style={{ padding: 32, textAlign: 'center' }}>불러오는 중…</div>
        ) : (
          <>
            <p className="page-subtitle">
              {session?.courseTitle ?? 'AI 자동화 기초 5기'} ·{' '}
              {session?.scheduledAt ?? '2026-05-15'} · 19:30-21:00
            </p>

            <div className="card" style={{ background: 'var(--color-surface-alt)' }}>
              ✨ <strong>Zoom 출결 자동 수집 완료</strong><br />
              출석 <span className="badge badge-success">{session?.present ?? 9}</span>
              {' '}· 지각 <span className="badge badge-warning">{session?.late ?? 2}</span>
              {' '}· 결석 <span className="badge badge-error">{session?.absent ?? 1}</span>
            </div>

            {absentRecords.length > 0 && (
              <>
                <h2 className="section-title">결석 {absentRecords.length}명 — 자동 알림 예정</h2>
                {absentRecords.map((r, idx) => (
                  <div key={idx} className="list-row">
                    <span className="avatar">박</span>
                    <div className="row-body">
                      <div className="row-title">
                        {r.adjustedBy ?? `결석자 ${idx + 1}`} <span className="badge badge-error">결석</span>
                      </div>
                      <div className="meta">사유 미입력</div>
                      <label className="check-row" style={{ marginTop: 8 }}>
                        <input type="checkbox" defaultChecked />
                        녹화본 자동 발송 (기본)
                      </label>
                    </div>
                  </div>
                ))}
              </>
            )}

            {absentRecords.length === 0 && (
              <div className="meta" style={{ padding: 16, textAlign: 'center' }}>
                결석자가 없습니다
              </div>
            )}

            <h2 className="section-title">강사 재량 보정</h2>
            {lateAdjustList.map((s) => (
              <div key={s.studentId} className="list-row">
                <span className="avatar">{s.name.charAt(0)}</span>
                <div className="row-body">
                  <div className="row-title">
                    {s.name} <span className="badge badge-warning">지각 {s.lateMin}분</span>
                  </div>
                  <div style={{ display: 'flex', gap: 8, marginTop: 8 }}>
                    <button
                      className="btn btn-sm btn-secondary"
                      onClick={() => setAdjust(s.studentId, 1)}
                    >
                      출석 인정
                    </button>
                    <button
                      className="btn btn-sm btn-secondary"
                      onClick={() => setAdjust(s.studentId, 2)}
                    >
                      지각 유지
                    </button>
                    <button
                      className="btn btn-sm btn-secondary"
                      onClick={() => setAdjust(s.studentId, 0)}
                    >
                      결석
                    </button>
                  </div>
                  {adjustments[s.studentId] !== undefined && (
                    <div className="meta" style={{ marginTop: 4, color: 'var(--color-primary)' }}>
                      조정: {adjustments[s.studentId] === 1 ? '출석' : adjustments[s.studentId] === 2 ? '지각' : '결석'}
                    </div>
                  )}
                </div>
              </div>
            ))}

            <div style={{ marginTop: 16 }}>
              <label className="form-label">회차 선택</label>
              <div className="input-row">
                {Array.from(
                  { length: courseList?.items?.find((c) => c.courseId === currentCourseId)?.sessions ?? 0 },
                  (_, i) => i + 1
                ).map((n) => (
                  <button
                    key={n}
                    className={`btn ${sessionNo === n ? 'btn-primary' : 'btn-secondary'} btn-sm`}
                    onClick={() => setSessionNo(n)}
                  >
                    {n}회차
                  </button>
                ))}
              </div>
            </div>

            <div className="sticky-footer">
              <button
                className="btn btn-primary btn-block"
                onClick={handleConfirm}
                disabled={updateAttendance.isPending}
              >
                {updateAttendance.isPending ? '저장 중…' : '출결 확정 + 발송 →'}
              </button>
            </div>
          </>
        )}
      </section>
    </MainLayout>
  )
}
