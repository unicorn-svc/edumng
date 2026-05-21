import { useState } from 'react'
import { useRouter } from 'next/router'
import Link from 'next/link'
import { MainLayout } from '@/components/layout/MainLayout'
import { StatusBadge } from '@/components/ui/Badge'
import { useCourseDetail } from '@/hooks/useCourse'
import { usePaymentMatches, useConfirmAllPaymentMatches } from '@/hooks/useEnroll'
import { useChannelStats } from '@/hooks/useChannelStats'
import { useToast } from '@/store/toastStore'

const TABS = ['개요', '모집', '회차·출결', '수료', '후기']

export default function CourseDetailPage() {
  const router = useRouter()
  const { id } = router.query as { id: string }
  const [activeTab, setActiveTab] = useState(1)
  const toast = useToast()

  const { data: course, isLoading } = useCourseDetail(id)
  const { data: matchData } = usePaymentMatches(id)
  const { data: channelStats } = useChannelStats(id)
  const confirmAll = useConfirmAllPaymentMatches(id)
  const CHANNEL_DATA = (channelStats?.items ?? []).map((c) => ({
    name: c.channel,
    applied: c.applied,
    paid: c.paid,
  }))

  const pendingMatches = matchData?.items?.filter((m) => m.status !== 'CONFIRMED') ?? []
  const enrolledCount = course?.enrolledCount ?? 0
  const capacity = course?.capacity ?? 0
  const fillPct = capacity > 0 ? Math.round((enrolledCount / capacity) * 100) : 0

  function handleConfirmAll() {
    const ids = pendingMatches.map((m) => m.matchId)
    confirmAll.mutate(ids, {
      onSuccess: () => toast(`${ids.length}건 일괄 확정 · 자동 안내·디스코드 초대 발송됨`),
    })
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

  return (
    <MainLayout>
      <section className="page-section">
        <button className="btn-text" onClick={() => router.back()}>← 뒤로</button>
        <h1 className="page-title">{course?.title ?? '-'}</h1>
        <div style={{ display: 'flex', gap: 8, marginBottom: 16 }}>
          <StatusBadge status={course?.status ?? 'open'} />
          {course?.dDay != null && (
            <span className="badge badge-success">D-{course.dDay} 마감</span>
          )}
        </div>

        <nav className="tabs" aria-label="강의 탭">
          {TABS.map((tab, i) => (
            <button
              key={tab}
              className={`tab-item ${activeTab === i ? 'active' : ''}`}
              aria-current={activeTab === i ? 'page' : undefined}
              onClick={() => setActiveTab(i)}
            >
              {tab}
            </button>
          ))}
        </nav>

        {activeTab === 1 && (
          <>
            <h2 className="section-title">
              모집 현황 {enrolledCount}/{capacity}명 ({fillPct}%)
            </h2>
            <div
              className="progress"
              role="progressbar"
              aria-valuenow={fillPct}
              aria-valuemin={0}
              aria-valuemax={100}
            >
              <div className="bar" style={{ width: `${fillPct}%` }} />
            </div>

            <h2 className="section-title">채널별 유입</h2>
            <div className="card" style={{ padding: 0, overflow: 'hidden' }}>
              <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 14 }}>
                <thead style={{ background: 'var(--color-surface)' }}>
                  <tr>
                    <th style={{ padding: '8px 12px', textAlign: 'left' }}>채널</th>
                    <th style={{ padding: '8px 12px' }}>신청</th>
                    <th style={{ padding: '8px 12px' }}>입금</th>
                  </tr>
                </thead>
                <tbody>
                  {CHANNEL_DATA.map((ch) => (
                    <tr key={ch.name}>
                      <td style={{ padding: '8px 12px' }}>{ch.name}</td>
                      <td style={{ textAlign: 'center' }}>{ch.applied}명</td>
                      <td style={{ textAlign: 'center' }}>{ch.paid}명</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <h2 className="section-title">입금 확정 대기 {pendingMatches.length}건</h2>
            <ul aria-label="입금 대기 목록">
              {pendingMatches.map((m) => (
                <li key={m.matchId} className="list-row" role="listitem">
                  <div className="row-body">
                    <div className="row-title">
                      👤 {m.studentName} · {(m.amount ?? 0).toLocaleString()}원
                    </div>
                    {m.depositorName !== m.studentName ? (
                      <div className="meta" style={{ color: 'var(--color-warning)' }}>
                        ⚠ 입금자명 "{m.depositorName}" 불일치 (AI 매칭 근거: 금액+시간 일치)
                      </div>
                    ) : (
                      <div className="meta" style={{ color: 'var(--color-success)' }}>
                        ✓ AI 매칭 근거: 예금주·금액·시간 모두 일치
                      </div>
                    )}
                    <div className="meta" style={{ marginTop: 6, fontStyle: 'italic' }}>
                      신뢰도 {Math.round((m.confidence ?? 0) * 100)}%
                    </div>
                  </div>
                </li>
              ))}
              {pendingMatches.length === 0 && (
                <li className="meta" style={{ padding: 16, textAlign: 'center' }}>
                  대기 중인 입금이 없습니다
                </li>
              )}
            </ul>

            {pendingMatches.length > 0 && (
              <div className="sticky-footer">
                <button
                  className="btn btn-primary btn-block"
                  onClick={handleConfirmAll}
                  disabled={confirmAll.isPending}
                >
                  한 번에 확정 {pendingMatches.length}건 →
                </button>
              </div>
            )}
          </>
        )}

        {activeTab === 0 && (
          <div className="card" style={{ marginTop: 16 }}>
            <div className="meta">강의 기본 정보</div>
            <div style={{ marginTop: 8 }}>
              <div>회차 수: {course?.sessions ?? '-'}회차</div>
              <div>정원: {course?.capacity ?? '-'}명</div>
              <div>수강료: {(course?.price ?? 0).toLocaleString()}원</div>
              {course?.earlyBirdPrice && (
                <div>Early Bird: {course.earlyBirdPrice.toLocaleString()}원</div>
              )}
            </div>
          </div>
        )}

        {activeTab === 2 && (
          <div style={{ marginTop: 16 }}>
            <Link href="/attendance" className="btn btn-primary btn-block">
              출결 관리로 이동 →
            </Link>
          </div>
        )}

        {activeTab === 3 && (
          <div className="card" style={{ marginTop: 16 }}>
            <div className="meta">수료 현황</div>
            <div style={{ marginTop: 8 }}>
              수료자 {course?.completedCount ?? '-'}명 / 수료율 {course?.completionRate ?? '-'}%
            </div>
          </div>
        )}

        {activeTab === 4 && (
          <div style={{ marginTop: 16 }}>
            <Link href="/reviews" className="btn btn-secondary btn-block">
              후기·SNS 카드 →
            </Link>
          </div>
        )}
      </section>
    </MainLayout>
  )
}
