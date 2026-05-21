import Link from 'next/link'
import { MainLayout } from '@/components/layout/MainLayout'
import { StatusBadge } from '@/components/ui/Badge'
import { useCockpitSummary } from '@/hooks/useEdumng'
import { usePaymentMatches } from '@/hooks/useEnroll'
import { useAuth } from '@/hooks/useAuth'
import { useCourseList } from '@/hooks/useCourse'
import { useCockpitActions } from '@/hooks/useCockpitActions'

function AnimatedNumber({ value }: { value: number }) {
  return <>{value.toLocaleString()}</>
}

export default function HomePage() {
  const { instructorId, user } = useAuth()
  const { data: courseList } = useCourseList()
  const currentCourseId =
    courseList?.items?.find((c) => c.status === 'progress')?.courseId
    ?? courseList?.items?.[0]?.courseId
    ?? ''
  const { data: cockpit } = useCockpitSummary(instructorId ?? '', currentCourseId)
  const { data: matches } = usePaymentMatches(currentCourseId)
  const { data: actions } = useCockpitActions(instructorId ?? '')

  const pendingCount = matches?.items?.filter((m) => m.status !== 'CONFIRMED').length ?? 0
  const cards = cockpit?.cards ?? []

  function cardCount(type: string): number {
    const card = cards.find((c) => c.type === type)
    return card?.count ?? 0
  }

  const kpiItems = [
    { label: '입금 대기', value: pendingCount },
    { label: '평균 출석률', value: cardCount('AVG_ATTENDANCE') },
    { label: '수료자', value: cardCount('COMPLETED_STUDENTS') },
    { label: '환불', value: cardCount('REFUND_COUNT') },
  ]

  return (
    <MainLayout>
      <section className="page-section">
        <h1 className="page-title">안녕하세요, {user?.name ?? '강사'}님</h1>
        <p className="page-subtitle">
          오늘 처리할 액션 <strong>{actions?.totalCount ?? 0}건</strong>
        </p>

        {(actions?.items ?? []).map((a) => (
          <div
            key={a.type}
            className={`action-card alert-${a.severity}`}
            role="article"
          >
            <div className="action-body">
              <div className="action-title">{a.title}</div>
              <div className="action-meta">{a.meta}</div>
              {a.ctaLabel && a.ctaHref && (
                <div className="action-cta">
                  <Link href={a.ctaHref} className="btn btn-primary btn-sm">
                    {a.ctaLabel}
                  </Link>
                </div>
              )}
            </div>
          </div>
        ))}
        {(actions?.totalCount ?? 0) === 0 && (
          <div className="action-card" role="article">
            <div className="action-body">
              <div className="action-title">✨ 오늘 처리할 액션이 없습니다</div>
              <div className="action-meta">강의 일정·입금 매칭·후기를 잘 챙기고 계세요</div>
            </div>
          </div>
        )}

        <h2 className="section-title">운영 지표</h2>
        <div className="kpi-grid">
          {kpiItems.map((item) => (
            <div key={item.label} className="kpi-card">
              <div className="label">{item.label}</div>
              <div className="value">
                <AnimatedNumber value={item.value} />
              </div>
            </div>
          ))}
        </div>

        <h2 className="section-title">실시간 이벤트</h2>
        <ul aria-label="실시간 이벤트 피드">
          {cards.length > 0 ? cards.map((card, i) => (
            <li key={i} className="list-row" role="listitem">
              <div className="row-body">
                <div className="row-title">{card.title}</div>
                <div className="meta">{card.updatedAt ? card.updatedAt.slice(11, 16) : ''}</div>
              </div>
              <StatusBadge status={card.severity === 'NORMAL' ? 'completed' : 'progress'} />
            </li>
          )) : (
            <li className="meta" style={{ padding: '16px 0', textAlign: 'center' }}>
              실시간 이벤트가 없습니다
            </li>
          )}
        </ul>
      </section>
    </MainLayout>
  )
}
