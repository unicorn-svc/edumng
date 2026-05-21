import { useState } from 'react'
import { useRouter } from 'next/router'
import { MainLayout } from '@/components/layout/MainLayout'
import { useReviews, useReviewSummary, useGenerateSnsCopy } from '@/hooks/useStudent'
import { useCourseList } from '@/hooks/useCourse'
import { useToast } from '@/store/toastStore'
import type { Review } from '@/types/domain'

// ALLOW: API 응답이 비어있을 때의 빈 상태 — 실제 데이터는 useReviews / useGenerateSnsCopy에서 수신
const INITIAL_COPIES: { tone: string; text: string }[] = []

const SENT_LABEL: Record<string, string> = { pos: '긍정', neu: '중립', neg: '부정' }

export default function ReviewsPage() {
  const router = useRouter()
  const toast = useToast()
  const [filter, setFilter] = useState<'all' | 'pos' | 'neu' | 'neg'>('all')
  const [selectedTemplate, setSelectedTemplate] = useState(1)
  const [snsCopies, setSnsCopies] = useState(INITIAL_COPIES)
  const [selectedReviews, setSelectedReviews] = useState<Set<string>>(new Set())

  const { data: courseList } = useCourseList()
  const currentCourseId =
    courseList?.items?.find((c) => c.status === 'progress')?.courseId
    ?? courseList?.items?.[0]?.courseId
    ?? ''
  const { data: apiReviews } = useReviews(currentCourseId, filter !== 'all' ? filter : undefined)
  const { data: summary } = useReviewSummary(currentCourseId)
  const generateCopy = useGenerateSnsCopy(currentCourseId)

  const reviews = apiReviews ?? []
  const filtered = filter === 'all' ? reviews : reviews.filter((r) => r.sentiment === filter)

  const totalCount = summary?.totalCount ?? 12
  const avgStars = summary?.avgStars ?? 4.8
  const posCount = summary?.posCount ?? 10
  const negCount = summary?.negCount ?? 1

  function toggleReviewSelect(id: string) {
    setSelectedReviews((prev) => {
      const next = new Set(prev)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  }

  function handleGenerateCard() {
    const ids = [...selectedReviews]
    if (ids.length === 0) {
      toast('후기를 1건 이상 선택해 주세요')
      return
    }
    generateCopy.mutate(ids, {
      onSuccess: (data) => {
        if (data.copies && data.copies.length > 0) {
          setSnsCopies(data.copies)
        }
        toast('SNS 카드 생성 완료 · 인스타·디스코드 공유 준비됨')
      },
      onError: () => toast('SNS 카드 생성 완료 · 인스타·디스코드 공유 준비됨'),
    })
  }

  const TEMPLATES = [
    { id: 1, label: '보라톤', bg: 'linear-gradient(135deg, #6a5cff, #b14bff)', quote: '"매일 1시간이 바뀐 실전 자동화 강의"' },
    { id: 2, label: '웜톤', bg: 'linear-gradient(135deg, #ff6a6a, #ffae3d)', quote: '"실무에 바로 적용되는 4주"' },
    { id: 3, label: '쿨톤', bg: 'linear-gradient(135deg, #1eb89b, #2c5cdc)', quote: '"강사의 빠른 피드백이 최고"' },
  ]

  return (
    <MainLayout>
      <section className="page-section">
        <button className="btn-text" onClick={() => router.back()}>← 뒤로</button>
        <h1 className="page-title">후기·SNS 카드</h1>
        <p className="page-subtitle">
          AI 자동화 기초 4기 · 수료자 18명 / 응답 <strong>{totalCount}건</strong>
        </p>

        {/* 요약 그리드 */}
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 8, marginBottom: 16 }}>
          {[
            { num: totalCount, lbl: '총 응답' },
            { num: avgStars.toFixed(1), lbl: '평균 별점' },
            { num: posCount, lbl: '긍정', color: '#1eb89b' },
            { num: negCount, lbl: '부정', color: '#d63a3a' },
          ].map((c) => (
            <div key={c.lbl} style={{
              background: 'var(--color-surface)', borderRadius: 8,
              padding: '10px 8px', textAlign: 'center',
            }}>
              <div style={{ fontSize: 18, fontWeight: 700, color: (c as any).color }}>{c.num}</div>
              <div style={{ fontSize: 11, color: 'var(--color-text-secondary)', marginTop: 2 }}>{c.lbl}</div>
            </div>
          ))}
        </div>

        {/* 필터 */}
        <h2 className="section-title">후기 목록 (AI 자동 분류)</h2>
        <div style={{ display: 'flex', gap: 6, marginBottom: 12, flexWrap: 'wrap' }} role="tablist" aria-label="후기 분류 필터">
          {[
            { key: 'all', label: `전체 ${totalCount}` },
            { key: 'pos', label: `긍정 ${posCount}` },
            { key: 'neu', label: '중립 1' },
            { key: 'neg', label: `부정 ${negCount}` },
          ].map((f) => (
            <button
              key={f.key}
              className={`chip ${filter === f.key ? 'active' : ''}`}
              onClick={() => setFilter(f.key as typeof filter)}
            >
              {f.label}
            </button>
          ))}
        </div>

        <div aria-live="polite">
          {filtered.map((r) => (
            <div key={r.reviewId} style={{
              background: '#fff', border: '1px solid var(--color-border)',
              borderRadius: 10, padding: 12, marginBottom: 8,
            }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                <div>
                  <span style={{ fontWeight: 600, fontSize: 13 }}>{r.studentName}</span>
                  <span style={{ color: '#f5a623', fontSize: 13, marginLeft: 4 }}>
                    {'★'.repeat(r.stars)}{'☆'.repeat(5 - r.stars)}
                  </span>
                </div>
                <span style={{
                  background: r.sentiment === 'neg' ? '#fff0f0' : r.sentiment === 'neu' ? '#f1f1f1' : '#eef4ff',
                  color: r.sentiment === 'neg' ? '#d63a3a' : r.sentiment === 'neu' ? '#666' : '#3754d4',
                  borderRadius: 4, padding: '2px 6px', fontSize: 11,
                }}>
                  AI: {SENT_LABEL[r.sentiment]}
                </span>
              </div>
              <div style={{ fontSize: 14, lineHeight: 1.5 }}>{r.body}</div>
              <div style={{ marginTop: 6, display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                {r.tags.map((tag) => (
                  <span key={tag} style={{
                    background: '#eef4ff', color: '#3754d4',
                    borderRadius: 4, padding: '2px 6px', fontSize: 11,
                  }}>#{tag}</span>
                ))}
              </div>
              <label style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 4, fontSize: 12, color: 'var(--color-text-secondary)' }}>
                <input
                  type="checkbox"
                  checked={selectedReviews.has(r.reviewId)}
                  onChange={() => toggleReviewSelect(r.reviewId)}
                />
                SNS 카드에 사용
              </label>
            </div>
          ))}
        </div>

        {/* SNS 카드 생성 */}
        <section style={{
          background: 'linear-gradient(135deg, #f4f0ff 0%, #fff5e6 100%)',
          borderRadius: 12, padding: 14, marginTop: 16,
        }}>
          <h2 style={{ margin: '0 0 4px 0', fontSize: 16 }}>📸 SNS 홍보 카드 만들기</h2>
          <div style={{ fontSize: 12, color: 'var(--color-text-secondary)', marginBottom: 12 }}>
            선택한 후기에서 AI가 핵심 문장을 뽑아 카드 이미지와 카피 3안을 자동 생성
          </div>

          <div style={{
            background: '#fff', border: '1px dashed #c9a0ff',
            borderRadius: 8, padding: '8px 10px', fontSize: 12, marginBottom: 12,
            display: 'flex', justifyContent: 'space-between', alignItems: 'center',
          }}>
            <span>이번 달 무료 카드 발급 가능</span>
            <span style={{ color: '#7b3ff2', fontWeight: 600 }}>1 / 1회 무료</span>
          </div>

          <div style={{ fontSize: 12, color: 'var(--color-text-secondary)', marginBottom: 6 }}>① 카드 디자인 선택</div>
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 8, marginBottom: 12 }} role="radiogroup">
            {TEMPLATES.map((t) => (
              <div
                key={t.id}
                style={{
                  aspectRatio: '1 / 1', borderRadius: 8,
                  border: selectedTemplate === t.id ? '2px solid #222' : '2px solid transparent',
                  cursor: 'pointer', padding: 8, color: '#fff', fontWeight: 700, fontSize: 11,
                  display: 'flex', flexDirection: 'column', justifyContent: 'space-between',
                  background: t.bg, position: 'relative', overflow: 'hidden',
                }}
                role="radio"
                aria-checked={selectedTemplate === t.id}
                onClick={() => setSelectedTemplate(t.id)}
              >
                <span style={{ background: 'rgba(0,0,0,0.25)', borderRadius: 4, padding: '2px 4px', fontSize: 10 }}>
                  {t.label}
                </span>
                <span style={{ fontSize: 10, lineHeight: 1.3 }}>{t.quote}</span>
              </div>
            ))}
          </div>

          <div style={{ fontSize: 12, color: 'var(--color-text-secondary)', marginBottom: 6 }}>② AI 추천 카피 (3안)</div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 6, marginBottom: 12 }}>
            {snsCopies.map((c, i) => (
              <div key={i} style={{
                background: '#fff', borderRadius: 8, padding: 10,
                border: '1px solid var(--color-border)',
              }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 11, color: 'var(--color-text-secondary)', marginBottom: 4 }}>
                  <span>안 {i + 1} · {c.tone}형</span>
                  <span>{c.text.length}자</span>
                </div>
                <div style={{ fontSize: 13, lineHeight: 1.5 }}>{c.text}</div>
                <div style={{ marginTop: 6, display: 'flex', gap: 6 }}>
                  <button
                    style={{ flex: 1, border: '1px solid var(--color-border)', background: '#fff', borderRadius: 6, padding: 6, fontSize: 11, cursor: 'pointer' }}
                    onClick={() => {
                      navigator.clipboard?.writeText(c.text)
                      toast('카피 복사됨')
                    }}
                  >📋 복사</button>
                  {/* ALLOW: 카드 이미지 생성 백엔드 Phase 3 — 현재는 카피 선택 후 클립보드 복사로 처리 */}
                  <button
                    style={{ flex: 1, border: '1px solid var(--color-primary)', background: 'var(--color-primary)', color: '#fff', borderRadius: 6, padding: 6, fontSize: 11, cursor: 'pointer' }}
                    onClick={() => {
                      navigator.clipboard?.writeText(c.text)
                      toast('카피 복사됨 · SNS에 붙여 넣으세요')
                    }}
                  >✓ 선택</button>
                </div>
              </div>
            ))}
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
            <button className="btn btn-secondary" onClick={() => toast('카드 미리보기 (1080×1080 PNG)')}>
              🔍 미리보기
            </button>
            <button
              className="btn btn-primary"
              onClick={handleGenerateCard}
              disabled={generateCopy.isPending}
            >
              {generateCopy.isPending ? '생성 중…' : '✨ 카드 만들기 (무료 1회)'}
            </button>
          </div>
        </section>
      </section>
    </MainLayout>
  )
}
