import { useState } from 'react'
import { MainLayout } from '@/components/layout/MainLayout'
import { useStats, useCourseList } from '@/hooks/useCourse'
import { useAuth } from '@/hooks/useAuth'

import type { CohortLtv, ChannelConversion } from '@/types/domain'

// ALLOW: API 응답이 비어있을 때의 빈 상태 — 실제 데이터는 useStats에서 수신
const EMPTY_COHORT: CohortLtv[] = []
const EMPTY_CHANNELS: ChannelConversion[] = []
const EMPTY_INCIDENTS: { label: string; count: number; level: 'success' | 'warning' | 'error' }[] = []

function CohortBar({ generation, ltv, repurchaseCount, inProgress, max }: {
  generation: string; ltv: number; repurchaseCount: number; inProgress: boolean; max: number
}) {
  const pct = max > 0 ? Math.round((ltv / max) * 100) : 0
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 8 }}>
      <span style={{ minWidth: 28, fontSize: 12, color: 'var(--color-text-secondary)' }}>{generation}</span>
      <div style={{ flex: 1, height: 8, background: 'var(--color-surface)', borderRadius: 'var(--radius-pill)', overflow: 'hidden' }}>
        <div style={{ width: `${pct}%`, height: '100%', background: inProgress ? 'var(--color-info)' : 'var(--color-primary)', borderRadius: 'var(--radius-pill)' }} />
      </div>
      <span style={{ minWidth: 80, fontSize: 12, textAlign: 'right' }}>
        {Math.round(ltv / 1000)}K원{repurchaseCount > 0 ? ` (재구매 ${repurchaseCount})` : ''}{inProgress ? ' (진행)' : ''}
      </span>
    </div>
  )
}

export default function StatsPage() {
  const [period, setPeriod] = useState('30d')
  const [courseFilter, setCourseFilter] = useState('')
  const { instructorId } = useAuth()
  const { data: statsData } = useStats(instructorId ?? '', period, courseFilter || undefined)
  const { data: courseList } = useCourseList()

  const totalRevenue = statsData?.totalRevenue ?? 0
  const totalStudents = statsData?.totalStudents ?? 0
  const repurchaseRate = statsData?.repurchaseRate ?? 0
  const repurchaseCount = statsData?.repurchaseCount ?? 0
  const referralCount = statsData?.referralCount ?? 0
  const referralReward = statsData?.referralRewardKrw ?? 0
  const revenueMom = statsData?.revenueMomPct ?? 0
  const studentsMom = statsData?.studentsMomDelta ?? 0

  const cohort = statsData?.cohort ?? EMPTY_COHORT
  const channels = statsData?.channels ?? EMPTY_CHANNELS
  const incidents = statsData?.incidents ?? EMPTY_INCIDENTS
  const maxLtv = Math.max(...cohort.map((c) => c.ltv))

  const KPI = [
    { label: '누적 매출', value: `${totalRevenue.toLocaleString()}원`, trend: `↑ ${revenueMom}% MoM` },
    { label: '누적 수강생', value: totalStudents, trend: `↑ ${studentsMom}명 MoM` },
    { label: '재구매율', value: `${repurchaseRate}%`, trend: `${repurchaseCount}명 / ${totalStudents}` },
    { label: '추천 성과', value: `${referralCount}명`, trend: `보상 ${referralReward.toLocaleString()}원` },
  ]

  return (
    <MainLayout>
      <section className="page-section">
        <h1 className="page-title">통계</h1>
        <div style={{ display: 'flex', gap: 8, marginBottom: 12 }}>
          <select
            className="select"
            style={{ flex: 1, height: 36, fontSize: 13 }}
            value={period}
            onChange={(e) => setPeriod(e.target.value)}
          >
            <option value="30d">최근 30일</option>
            <option value="90d">최근 90일</option>
            <option value="all">전체</option>
          </select>
          <select
            className="select"
            style={{ flex: 1, height: 36, fontSize: 13 }}
            value={courseFilter}
            onChange={(e) => setCourseFilter(e.target.value)}
          >
            <option value="">전체 강좌</option>
            {courseList?.items?.map((c) => (
              <option key={c.courseId} value={c.courseId}>{c.title}</option>
            ))}
          </select>
        </div>

        <h2 className="section-title">핵심 지표 (8개월 누적)</h2>
        <div className="kpi-grid">
          {KPI.map((k) => (
            <div key={k.label} className="kpi-card">
              <div className="label">{k.label}</div>
              <div className="value">{k.value}</div>
              <div className="trend">{k.trend}</div>
            </div>
          ))}
        </div>

        <h2 className="section-title">기수별 LTV (코호트)</h2>
        <div className="card">
          {cohort.map((c) => (
            <CohortBar
              key={c.generation}
              generation={c.generation}
              ltv={c.ltv}
              repurchaseCount={c.repurchaseCount}
              inProgress={c.inProgress ?? false}
              max={maxLtv}
            />
          ))}
        </div>

        <h2 className="section-title">채널별 전환</h2>
        <div className="card">
          {channels.map((ch) => (
            <div key={ch.channel} style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 8 }}>
              <span style={{ minWidth: 56, fontSize: 12, color: 'var(--color-text-secondary)' }}>
                {ch.channel}
              </span>
              <div style={{ flex: 1, height: 8, background: 'var(--color-surface)', borderRadius: 'var(--radius-pill)', overflow: 'hidden' }}>
                <div style={{ width: `${ch.rate}%`, height: '100%', background: 'var(--color-secondary)', borderRadius: 'var(--radius-pill)' }} />
              </div>
              <span style={{ minWidth: 36, fontSize: 12, textAlign: 'right' }}>{ch.rate}%</span>
            </div>
          ))}
        </div>

        <h2 className="section-title">운영 사고 (이번 분기)</h2>
        <div className="card">
          {incidents.map((inc) => (
            <div key={inc.label} style={{ display: 'flex', justifyContent: 'space-between', padding: '6px 0' }}>
              <span>{inc.level === 'success' ? '✓' : '⚠'} {inc.label}</span>
              <span className={`badge badge-${inc.level}`}>{inc.count}건</span>
            </div>
          ))}
        </div>
      </section>
    </MainLayout>
  )
}
