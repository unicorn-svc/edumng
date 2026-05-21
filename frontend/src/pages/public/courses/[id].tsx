import Link from 'next/link'
import { useRouter } from 'next/router'
import { useCourseDetail } from '@/hooks/useCourse'
import { useInstructorSettings } from '@/hooks/useStudent'

const CURRICULUM = [
  { day: '1일차', topic: '엔터프라이즈 AI 서비스 이해', detail: 'AI 서비스 동향·아키텍처·기업 사례', lab: '-', hours: '3H' },
  { day: '1일차', topic: 'AI툴 기본 사용법', detail: 'Claude Code · Codex 기본 사용법, MCP 추가, 프롬프트 5대 구성 요소', lab: 'Claude Code 스킬·에이전트 개발 실습', hours: '1H' },
  { day: '1일차', topic: '업무 자동화 플러그인 개발', detail: 'DMAP 플러그인 개요·구조·설치·사용법', lab: '웹+유튜브 검색 레포트 작성 플러그인 개발', hours: '2H' },
  { day: '2일차', topic: '업무자동화 MAS 개발', detail: 'MAS 정의·필요성, SAS 패턴, LangGraph, Abra 플러그인', lab: 'KT 채널 활용 AI 소상공인 마케팅 지원 서비스', hours: '4H' },
]

const REVIEWS = [
  { body: '"혼자였다면 1년 걸렸을 학습을 4주에 압축한 느낌이에요."', author: '김OO' },
  { body: '"무엇보다 강사님의 즉답 피드백이 좋았습니다."', author: '이OO' },
]

export default function PublicCoursePage() {
  const router = useRouter()
  const { id } = router.query as { id: string }
  const { data: course } = useCourseDetail(id)
  const { data: instructorSettings } = useInstructorSettings(course?.instructorId ?? '')

  const title = course?.title ?? 'AI 업무자동화 기초 5기'
  const enrolledCount = course?.enrolledCount ?? 12
  const capacity = course?.capacity ?? 20
  const price = course?.earlyBirdPrice ?? 79000
  const sessions = course?.sessions ?? 4

  return (
    <div className="app">
      <header className="top-header" role="banner">
        <span className="brand">edumng</span>
        <div className="header-actions">
          <Link href="/" className="btn-text">강사 로그인</Link>
        </div>
      </header>

      <main className="app-content">
        {/* 히어로 */}
        <section style={{ padding: 0 }}>
          <div style={{
            background: 'linear-gradient(135deg, var(--color-primary), var(--color-info))',
            color: '#fff',
            padding: '48px var(--space-md)',
            textAlign: 'center',
            position: 'relative',
            minHeight: 160,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            fontSize: 20,
            fontWeight: 700,
          }}>
            🎓 {title}
            <span style={{
              position: 'absolute', bottom: 12, right: 16,
              background: 'rgba(255,255,255,0.2)',
              borderRadius: 'var(--radius-pill)',
              padding: '2px 8px', fontSize: 11,
            }}>AI 도움으로 작성됨</span>
          </div>
        </section>

        <section className="page-section">
          {/* 헤드라인 */}
          <h1 className="page-title">{title}</h1>
          <p className="page-subtitle">"Zapier 없이도 시작할 수 있는 실무 자동화 4주 부트캠프"</p>

          <ul style={{ fontSize: 14, lineHeight: 2 }}>
            <li>📅 {sessions}회차 · 1.5시간 × 3회 + 토 집중 실습 (총 6시간)</li>
            <li>👥 정원 {capacity}명 (현재 {enrolledCount}명 신청)</li>
            <li>💰 Early Bird {price.toLocaleString()}원</li>
            <li>🔵 Zoom 라이브 + 디스코드 커뮤니티</li>
            <li>🎯 추천 수강대상: 업무 자동화에 AI를 활용하고 싶은 모든 직장인·1인 사업자</li>
            <li>📚 필요 선수지식: 기본 컴퓨터 활용 능력 (Python 비필수)</li>
          </ul>

          {/* 커리큘럼 */}
          <h2 className="section-title">
            커리큘럼 <span className="badge badge-info">v2.2 — 엑셀 기반 자동 렌더링</span>
          </h2>
          <div className="card" style={{ padding: 0, overflow: 'hidden' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', fontSize: 13 }}>
              <thead>
                <tr>
                  {['회차', '주제', '세부 내용', '실습/결과물', '시수'].map((h) => (
                    <th key={h} style={{
                      textAlign: 'left', padding: '8px 10px',
                      borderBottom: '1px solid var(--color-divider)',
                      background: 'var(--color-surface)', fontWeight: 600,
                    }}>{h}</th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {CURRICULUM.map((row, i) => (
                  <tr key={i}>
                    <td style={{ padding: '8px 10px', borderBottom: '1px solid var(--color-divider)', verticalAlign: 'top' }}>
                      <span style={{
                        display: 'inline-block', padding: '2px 6px',
                        background: 'var(--color-primary-soft)', color: 'var(--color-primary)',
                        borderRadius: 'var(--radius-pill)', fontSize: 11, fontWeight: 600,
                      }}>{row.day}</span>
                    </td>
                    <td style={{ padding: '8px 10px', borderBottom: '1px solid var(--color-divider)', verticalAlign: 'top' }}>
                      <strong>{row.topic}</strong>
                    </td>
                    <td style={{ padding: '8px 10px', borderBottom: '1px solid var(--color-divider)', verticalAlign: 'top', fontSize: 12 }}>{row.detail}</td>
                    <td style={{ padding: '8px 10px', borderBottom: '1px solid var(--color-divider)', verticalAlign: 'top', fontSize: 12 }}>{row.lab}</td>
                    <td style={{ padding: '8px 10px', borderBottom: '1px solid var(--color-divider)', verticalAlign: 'top' }}>{row.hours}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <p className="meta" style={{ marginTop: 8, fontStyle: 'italic' }}>
            ※ 수강생 수준 및 강사진에 따라 커리큘럼은 변경될 수 있습니다.
          </p>

          {/* 강사 소개 */}
          <h2 className="section-title">강사 소개 <span className="badge badge-info">v2.2 신규</span></h2>
          <article style={{
            border: '1px solid var(--color-border)',
            borderRadius: 'var(--radius-lg)',
            padding: 'var(--space-md)',
            marginBottom: 'var(--space-sm)',
          }}>
            <div style={{ display: 'flex', gap: 14, alignItems: 'center' }}>
              <span style={{
                width: 64, height: 64, borderRadius: '50%',
                background: 'linear-gradient(135deg, var(--color-primary), var(--color-info))',
                color: '#fff',
                display: 'inline-flex', alignItems: 'center', justifyContent: 'center',
                fontWeight: 700, fontSize: 24,
              }}>이</span>
              <div style={{ flex: 1 }}>
                <strong style={{ fontSize: 16 }}>이해경 (YET)</strong>
                <div className="meta" style={{ marginTop: 4 }}>총 경력 29년+ · 현업 경험 기반 Full-Cycle 실무 중심 교육</div>
                <div style={{ marginTop: 6 }}>
                  <span style={{
                    display: 'inline-flex', alignItems: 'baseline', gap: 4,
                    padding: '2px 8px',
                    background: 'var(--color-success-soft)', color: 'var(--color-success)',
                    borderRadius: 'var(--radius-pill)', fontSize: 12, fontWeight: 600,
                  }}>
                    ⭐ <span style={{ fontSize: 14 }}>96.3</span> / 100점
                  </span>
                  <span className="meta" style={{ marginLeft: 6 }}>출처: K은행 신입행원 부트캠프 (2025)</span>
                </div>
              </div>
            </div>
            <ul style={{ fontSize: 13, lineHeight: 1.9, marginTop: 12, paddingLeft: 18, listStyle: 'disc', color: 'var(--color-text-secondary)' }}>
              <li><strong>주요 경력</strong>: IBM PM·Architect·Agile Coach (5년) · 블로그 "온달의 해피클라우드" 운영</li>
              <li><strong>주요 강의이력</strong>: KTDS Digital Garage 1-5기 총괄 · KB DigiTech Bootcamp MVP 코칭</li>
            </ul>
            {[
              { text: '"기획부터 배포까지 디테일한 부분을 모두 배울 수 있어서 매우 큰 도움이 되었습니다"', src: '— K은행 신입행원 부트캠프 (2025)' },
              { text: '"DDD와 Event Storming을 통한 도메인 분석으로 시스템의 경계를 명확히 정의하고 서비스를 설계할 수 있게 되었습니다"', src: '— KTDS Digital Garage (만족도 4.6 / 5점)' },
            ].map((q, i) => (
              <div key={i} style={{
                background: 'var(--color-surface)',
                borderLeft: '3px solid var(--color-primary)',
                padding: '10px 12px',
                borderRadius: '0 var(--radius-md) var(--radius-md) 0',
                fontSize: 13, marginTop: 8, lineHeight: 1.7,
              }}>
                {q.text}
                <span style={{ fontSize: 11, color: 'var(--color-text-secondary)', display: 'block', marginTop: 4 }}>{q.src}</span>
              </div>
            ))}
          </article>

          {/* 후기 */}
          <h2 className="section-title">수강생 후기 (4기 수료생)</h2>
          {REVIEWS.map((r, i) => (
            <div key={i} className="card">{r.body} — {r.author}</div>
          ))}

          {/* 환불 정책 */}
          <h2 className="section-title">환불 정책</h2>
          <div style={{
            display: 'flex', gap: 8, alignItems: 'flex-start',
            padding: 'var(--space-md)',
            background: 'var(--color-info-soft)',
            borderRadius: 'var(--radius-lg)',
            marginBottom: 'var(--space-md)',
          }}>
            <span aria-hidden="true">ℹ️</span>
            <div>
              <strong>디지털 콘텐츠 청약철회 7일</strong>
              + 강사 정의 환불 (시작 D-3까지 전액)
            </div>
          </div>

          {/* 의무 게시 정보 */}
          <h2 className="section-title">의무 게시 정보 <span className="meta">(약관 v1.0 스냅샷)</span></h2>
          <div className="card" style={{
            background: 'var(--color-surface-alt)', fontSize: 12,
            color: 'var(--color-text-secondary)', lineHeight: 1.8,
          }}>
            {instructorSettings?.businessName && (
              <>상호: {instructorSettings.businessName}{instructorSettings.representative ? ` · 대표: ${instructorSettings.representative}` : ''}{instructorSettings.businessRegNo ? ` · 사업자번호: ${instructorSettings.businessRegNo}` : ''}<br /></>
            )}
            {instructorSettings?.ecommerceRegNo && (
              <>통신판매업 신고: {instructorSettings.ecommerceRegNo}<br /></>
            )}
            {(instructorSettings?.address || instructorSettings?.contactEmail || instructorSettings?.contactPhone) && (
              <>{instructorSettings.address ? `주소: ${instructorSettings.address}` : ''}{instructorSettings.contactEmail ? ` · ${instructorSettings.contactEmail}` : ''}{instructorSettings.contactPhone ? ` · ${instructorSettings.contactPhone}` : ''}</>
            )}
            <span className="meta" style={{ display: 'block', marginTop: 6 }}>
              ※ 본 강좌는 모집 시점의 약관 버전이 스냅샷으로 첨부되었습니다 (v2.2 정책)
            </span>
          </div>

          <div className="sticky-footer">
            <Link
              href={id ? `/enroll/${id}` : '#'}
              className="btn btn-primary btn-block"
            >
              신청하기 ({enrolledCount}/{capacity}) →
            </Link>
          </div>
        </section>
      </main>
    </div>
  )
}
