import { useRouter } from 'next/router'
import { MainLayout } from '@/components/layout/MainLayout'
import { StatusBadge } from '@/components/ui/Badge'
import { useStudentDetail } from '@/hooks/useStudent'
import { useRequestRefund } from '@/hooks/useEnroll'
import { useNotificationHistory } from '@/hooks/useNotificationHistory'
import { useToast } from '@/store/toastStore'

function AttendanceCell({ status, sessionNo }: { status: 1 | 0 | 2 | null; sessionNo: number }) {
  let cls = 'att-cell att-upcoming'
  let symbol = '○'
  let label = '예정'
  if (status === 1) { cls = 'att-cell att-present'; symbol = '✓'; label = '출석' }
  else if (status === 0) { cls = 'att-cell att-absent'; symbol = '✗'; label = '결석' }
  else if (status === 2) { cls = 'att-cell att-late'; symbol = '△'; label = '지각' }

  return (
    <div className={cls}>
      <span className="symbol">{symbol}</span>
      {sessionNo}회
      <div style={{ fontSize: 10 }}>{label}</div>
    </div>
  )
}

export default function StudentDetailPage() {
  const router = useRouter()
  const { id } = router.query as { id: string }
  const toast = useToast()
  const { data: student, isLoading } = useStudentDetail(id)
  const { data: notifyHistory } = useNotificationHistory(id)
  const requestRefund = useRequestRefund('')

  function handleRefund() {
    if (!student) return
    if (confirm('환불을 진행하시겠어요?\n결제 취소 · 디스코드 권한 회수 · 알림 발송이 자동으로 수행됩니다. 되돌릴 수 없습니다.')) {
      requestRefund.mutate(
        { enrollmentId: student.studentId, requesterType: 'INSTRUCTOR', reasonCode: 'INSTRUCTOR_REFUND' },
        { onSuccess: () => toast('환불 Saga 시작 · 처리 결과는 알림으로 전달됨') }
      )
    }
  }

  if (isLoading) {
    return (
      <MainLayout>
        <section className="page-section">
          <div className="meta" style={{ padding: 32, textAlign: 'center' }}>불러오는 중…</div>
        </section>
      </MainLayout>
    )
  }

  const attendance = student?.attendance ?? [1, 1, 2, null]

  return (
    <MainLayout>
      <section className="page-section">
        <button className="btn-text" onClick={() => router.back()}>← 뒤로</button>
        <h1 className="page-title">👤 {student?.name ?? '수강생'}</h1>
        <p className="page-subtitle">
          {student?.email} {student?.phone && `· ${student.phone}`}
        </p>

        <h2 className="section-title">수강 이력</h2>
        {student?.currentCourse && (
          <div className="card">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <strong>{student.currentCourse}</strong>
              <StatusBadge status={student.status} />
            </div>
            {student.paidAt && (
              <div className="meta" style={{ marginTop: 6 }}>입금 {student.paidAt}</div>
            )}
          </div>
        )}
        {student?.lastCompletedCourse && (
          <div className="card">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <strong>{student.lastCompletedCourse}</strong>
              <span className="badge badge-success">🟢 수료</span>
            </div>
            <div className="meta" style={{ marginTop: 6 }}>
              출석률 {student.lastAttRate ?? '-'}% {student.hasReview ? '· 후기 ✓' : ''}
            </div>
          </div>
        )}

        <h2 className="section-title">현재 강좌 출결</h2>
        <div className="attendance-grid">
          {attendance.map((s, i) => (
            <AttendanceCell key={i} status={s} sessionNo={i + 1} />
          ))}
        </div>
        <div className="card" style={{ marginTop: 8, fontSize: 14, background: 'var(--color-surface-alt)' }}>
          <strong>출석률 {attendance.filter(a => a === 1).length}/{attendance.length}회</strong><br />
          {attendance.filter(a => a === 1 || a === 2).length / attendance.filter(a => a !== null).length * 100 < 80 && (
            <span style={{ color: 'var(--color-warning)' }}>⚠ 수료 기준(80%)에 미달할 수 있습니다</span>
          )}
        </div>

        <h2 className="section-title">결제·환불</h2>
        <div className="card">
          <div>입금 확인됨</div>
          <div style={{ display: 'flex', gap: 8, marginTop: 8 }}>
            <button className="btn btn-secondary btn-sm" onClick={() => toast('영수증 재발급 큐 등록됨')}>
              영수증 재발급
            </button>
            <button
              className="btn btn-danger btn-sm"
              onClick={handleRefund}
              disabled={requestRefund.isPending}
            >
              환불 처리
            </button>
          </div>
        </div>

        {student?.discordId && (
          <>
            <h2 className="section-title">디스코드</h2>
            <div className="card">
              Discord ID: {student.discordId} <span className="badge badge-success">✓ 권한 부여</span>
            </div>
          </>
        )}

        <h2 className="section-title">알림 이력</h2>
        <ul aria-label="알림 발송 이력">
          {(notifyHistory?.items ?? []).map((n) => (
            <li key={n.notificationId} className="list-row">
              <div className="row-body">
                <div className="row-title">{n.title}</div>
                <div className="meta">{n.sentAt} · {n.channel} · {n.status}</div>
              </div>
            </li>
          ))}
          {(notifyHistory?.items?.length ?? 0) === 0 && (
            <li className="meta" style={{ padding: 16, textAlign: 'center' }}>발송된 알림이 없습니다</li>
          )}
        </ul>
      </section>
    </MainLayout>
  )
}
