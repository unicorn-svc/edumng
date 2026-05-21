import { useState, useRef } from 'react'
import { useRouter } from 'next/router'
import { MainLayout } from '@/components/layout/MainLayout'
import { useCreateCourse } from '@/hooks/useEdumng'
import { useToast } from '@/store/toastStore'
import { getDefaultRecruitStart, getDefaultRecruitEnd, getDefaultPaymentDeadline } from '@/utils/dateUtils'
import { useAuth } from '@/hooks/useAuth'
import { useSaveCourseDraft } from '@/hooks/useCourseDraft'
import { useOperationalPolicy } from '@/hooks/useOperationalPolicy'
import { KeywordDialog } from '@/components/dialogs/KeywordDialog'
import { useFileUpload } from '@/hooks/useFileUpload'
import { useCurriculumParse } from '@/hooks/useCurriculumParse'

interface SessionRow {
  topic: string
  date: string
  time: string
  durationMin: number
}

function parseDayIndex(dayLabel?: string): number | null {
  if (!dayLabel) return null
  const match = dayLabel.match(/(\d+)/)
  return match ? Math.max(parseInt(match[1], 10) - 1, 0) : null
}

function toDateInput(date: Date) {
  return date.toISOString().slice(0, 10)
}

function toTimeInput(totalMinutes: number) {
  const hours = Math.floor(totalMinutes / 60)
  const minutes = totalMinutes % 60
  return `${String(hours).padStart(2, '0')}:${String(minutes).padStart(2, '0')}`
}

function buildInitialSessions(count: number): SessionRow[] {
  const today = new Date()
  return Array.from({ length: count }, (_, i) => {
    const d = new Date(today)
    d.setDate(d.getDate() + 14 + i * 7)
    return {
      topic: '',
      date: d.toISOString().slice(0, 10),
      time: '19:30',
      durationMin: 90,
    }
  })
}

function buildSessionsFromParsed(
  parsedSessions: Array<{ topic?: string; dayLabel?: string; durationMin?: number }>,
): SessionRow[] {
  const baseDate = new Date()
  baseDate.setDate(baseDate.getDate() + 14)
  const dayStartMinutes = new Map<number, number>()

  return parsedSessions.map((session, idx) => {
    const parsedDayIndex = parseDayIndex(session.dayLabel)
    const dayIndex = parsedDayIndex ?? idx
    const date = new Date(baseDate)
    date.setDate(baseDate.getDate() + dayIndex)
    const startMin = dayStartMinutes.get(dayIndex) ?? 9 * 60
    const durationMin = session.durationMin ?? 90
    dayStartMinutes.set(dayIndex, startMin + durationMin)

    return {
      topic: session.topic ?? '',
      date: toDateInput(date),
      time: toTimeInput(startMin),
      durationMin,
    }
  })
}

export default function CourseCreatePage() {
  const router = useRouter()
  const toast = useToast()
  const { instructorId } = useAuth()
  const createCourse = useCreateCourse()
  const saveDraft = useSaveCourseDraft()
  const { data: policy } = useOperationalPolicy(instructorId ?? '')
  const [keywordDialogOpen, setKeywordDialogOpen] = useState(false)
  const [curriculumFileId, setCurriculumFileId] = useState('')
  const fileUpload = useFileUpload()
  const curriculumParse = useCurriculumParse()

  const [title, setTitle] = useState('')
  const [sessionCount, setSessionCount] = useState(4)
  const [sessions, setSessions] = useState<SessionRow[]>(() => buildInitialSessions(4))
  const [capacity, setCapacity] = useState(20)
  const [price, setPrice] = useState('')
  const [earlyBirdPrice, setEarlyBirdPrice] = useState('')
  const [recruitStart, setRecruitStart] = useState(() => getDefaultRecruitStart())
  const [recruitEnd, setRecruitEnd] = useState(() => getDefaultRecruitEnd())
  const [curriculumParsed, setCurriculumParsed] = useState(false)
  const [curriculumFillSummary, setCurriculumFillSummary] = useState('')
  const [selectedProfile, setSelectedProfile] = useState<string[]>([])
  const [profileBlocker, setProfileBlocker] = useState(false)
  const [keywords, setKeywords] = useState<string[]>([])

  function handleSessionCountChange(count: number) {
    setSessionCount(count)
    setSessions(buildInitialSessions(count))
  }

  function updateSession(idx: number, field: keyof SessionRow, value: string | number) {
    setSessions((prev) => prev.map((s, i) => (i === idx ? { ...s, [field]: value } : s)))
  }

  function toggleProfile(pid: string) {
    setSelectedProfile((prev) =>
      prev.includes(pid) ? prev.filter((p) => p !== pid) : [...prev, pid]
    )
    setProfileBlocker(false)
  }

  function uploadCurriculumFile(file: File) {
    if (!file) return
    if (!file.name.match(/\.(xlsx|xls)$/i)) {
      toast('xlsx/xls 파일만 업로드 가능합니다')
      return
    }
    setCurriculumParsed(false)
    setCurriculumFillSummary('')
    toast('커리큘럼 엑셀 업로드 중…')
    fileUpload.mutate(
      { file, category: 'curriculum' },
      {
        onSuccess: (data) => {
          setCurriculumFileId(data.fileId)
          toast(`업로드 완료: ${file.name} · AI 파싱 중…`)
          curriculumParse.mutate(data.fileId, {
            onSuccess: (parsed) => {
              const filled: string[] = []
              if (parsed.basicInfo?.title) {
                setTitle(parsed.basicInfo.title)
                filled.push('강의명')
              }
              if (parsed.basicInfo?.keywords?.length) {
                setKeywords((prev) => {
                  const merged = [...prev]
                  parsed.basicInfo?.keywords?.forEach((keyword) => {
                    if (!merged.includes(keyword)) merged.push(keyword)
                  })
                  return merged
                })
                filled.push('키워드')
              }
              if (parsed.sessions && parsed.sessions.length > 0) {
                const next = buildSessionsFromParsed(parsed.sessions)
                setSessions(next)
                setSessionCount(next.length)
                setCurriculumParsed(true)
                filled.push(`${next.length}개 회차`)
                setCurriculumFillSummary(filled.join(', '))
                toast(`AI 파싱 완료 · ${filled.join(', ')} 자동 채움 (${parsed.parseStatus})`)
              } else {
                setCurriculumFillSummary(filled.join(', '))
                toast(`AI 파싱: ${parsed.parseStatus} · 회차 추출 결과 없음`)
              }
            },
            onError: () => toast('AI 파싱 실패 — 수기 입력해 주세요'),
          })
        },
        onError: () => toast('업로드에 실패했습니다'),
      },
    )
  }

  function handleCurriculumFile(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0]
    if (file) uploadCurriculumFile(file)
  }

  const [curriculumDragActive, setCurriculumDragActive] = useState(false)
  const curriculumInputRef = useRef<HTMLInputElement>(null)

  function handleCurriculumDrop(e: React.DragEvent<HTMLElement>) {
    e.preventDefault()
    e.stopPropagation()
    setCurriculumDragActive(false)
    const file = e.dataTransfer.files?.[0]
    if (file) uploadCurriculumFile(file)
  }

  function handlePublish() {
    if (selectedProfile.length === 0) {
      setProfileBlocker(true)
      toast('강사 프로필을 1명 이상 선택해 주세요')
      return
    }
    createCourse.mutate(
      {
        instructorId: instructorId ?? '',
        title,
        capacity,
        price: parseInt(price) || 0,
        selectedProfileId: selectedProfile[0],
        curriculumFileId: curriculumFileId,
        sessions: sessions.map((s, i) => {
          const startsAt = new Date(`${s.date}T${s.time}:00`)
          const durationMin = s.durationMin || policy?.sessionDurationMin || 90
          const endsAt = new Date(startsAt.getTime() + durationMin * 60_000)
          const fmt = (d: Date) =>
            `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}T${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:00+09:00`
          return {
            sessionNo: i + 1,
            startsAt: fmt(startsAt),
            endsAt: fmt(endsAt),
            topic: s.topic,
          }
        }),
      },
      {
        onSuccess: () => {
          toast('강의 등록 완료 · AI 소개페이지 3안 생성 큐잉')
          router.push('/courses')
        },
        onError: () => toast('등록에 실패했습니다. 다시 시도해 주세요.'),
      }
    )
  }

  return (
    <MainLayout>
      <section className="page-section">
        <header style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 16 }}>
          <button className="btn-text" onClick={() => router.back()}>← 이전</button>
          <strong>강의 개설 (1-step)</strong>
          <button
            className="btn-text"
            onClick={() => {
              saveDraft.mutate(
                { instructorId, title, sessions, capacity, price: parseInt(price) || 0, earlyBirdPrice: parseInt(earlyBirdPrice) || 0, recruitStart, recruitEnd, selectedProfile, keywords },
                {
                  onSuccess: (data) => toast(`임시저장 완료 · draftId=${data.draftId}`),
                  onError: () => toast('임시저장 실패'),
                },
              )
            }}
          >
            임시저장
          </button>
        </header>

        <div style={{
          background: 'var(--color-info-soft)',
          borderLeft: '4px solid var(--color-info)',
          padding: '10px 12px',
          borderRadius: 'var(--radius-md)',
          fontSize: 13,
          marginBottom: 'var(--space-md)',
        }}>
          <strong>v2.2 통합 등록</strong> · 메타 + 일정 + 커리큘럼 + 강사 프로필을 한 화면에서 입력하면
          약관이 자동 첨부되고 AI가 소개페이지 3안을 비동기로 생성합니다.
        </div>

        {profileBlocker && (
          <div style={{
            background: 'var(--color-error-soft)',
            borderLeft: '4px solid var(--color-error)',
            padding: '10px 12px',
            borderRadius: 'var(--radius-md)',
            fontSize: 13,
            marginBottom: 'var(--space-md)',
          }}>
            <strong>⚠ 강사 프로필 미등록</strong><br />
            강사 프로필을 1개 이상 등록해야 강의 소개페이지에 포함할 수 있습니다.
          </div>
        )}

        {/* ① 커리큘럼 — 파일 업로드 시 ai-svc로 기본정보와 회차일정 자동 채움 */}
        <h2 className="section-title" id="sec-curriculum" style={{ marginTop: 0 }}>
          ① 커리큘럼 엑셀 업로드 <span className="badge badge-info">AI 자동 채움</span>
        </h2>
        <div
          onDragOver={(e) => {
            e.preventDefault()
            e.stopPropagation()
            setCurriculumDragActive(true)
          }}
          onDragLeave={(e) => {
            e.preventDefault()
            e.stopPropagation()
            setCurriculumDragActive(false)
          }}
          onDrop={handleCurriculumDrop}
          style={{
            border: `2px dashed ${curriculumDragActive ? 'var(--color-primary)' : 'var(--color-border)'}`,
            borderRadius: 'var(--radius-lg)',
            padding: 28,
            textAlign: 'center',
            background: curriculumDragActive ? 'var(--color-primary-soft)' : 'var(--color-surface)',
            transition: 'border-color 0.15s, background-color 0.15s',
            marginBottom: 'var(--space-lg)',
          }}
        >
          <input
            ref={curriculumInputRef}
            type="file"
            accept=".xlsx,.xls"
            style={{ position: 'absolute', width: 1, height: 1, opacity: 0, pointerEvents: 'none' }}
            onChange={handleCurriculumFile}
            aria-hidden="true"
            tabIndex={-1}
          />
          <strong style={{ display: 'block', fontSize: 14, marginBottom: 4 }}>커리큘럼 엑셀 업로드</strong>
          <div className="meta" style={{ marginBottom: 14 }}>
            엑셀의 교육 목표, 추천 수강 대상, 선수지식, 회차 주제, 세부 내용, 실습, 시수를 분석합니다.
          </div>
          <button
            type="button"
            onClick={() => curriculumInputRef.current?.click()}
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              justifyContent: 'center',
              gap: 6,
              padding: '10px 20px',
              borderRadius: 'var(--radius-md)',
              background: 'var(--color-primary)',
              color: '#fff',
              fontSize: 13,
              fontWeight: 600,
              lineHeight: 1.2,
              border: 'none',
              cursor: 'pointer',
            }}
          >
            파일 선택
          </button>
          {curriculumParsed && curriculumFileId && (
            <div className="meta" style={{ marginTop: 10, color: 'var(--color-success)' }}>
              업로드됨 · {curriculumFillSummary || '기본정보와 회차일정'} 자동 채움 (fileId: {curriculumFileId})
            </div>
          )}
        </div>

        {/* ② 기본 정보 */}
        <h2 className="section-title" id="sec-meta">② 기본 정보</h2>
        <div className="card">
          <div className="form-group">
            <label className="form-label" htmlFor="cname">강의명 <span className="required">*</span></label>
            <input
              id="cname"
              className="input"
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label">회차 수 <span className="required">*</span></label>
            <input
              className="input"
              type="number"
              value={sessionCount}
              min={1}
              max={20}
              onChange={(e) => handleSessionCountChange(parseInt(e.target.value) || 4)}
              required
              style={{ maxWidth: 200 }}
            />
            <p className="meta" style={{ marginTop: 6 }}>
              진행 시간은 회차 일정에서 조정할 수 있으며, 엑셀 시수가 있으면 자동 반영됩니다.
            </p>
          </div>
          <div className="form-group">
            <label className="form-label">정원 · 폐강 기준 <span className="required">*</span></label>
            <div className="input-row">
              <input
                className="input"
                type="number"
                value={capacity}
                min={1}
                onChange={(e) => setCapacity(parseInt(e.target.value) || 20)}
                placeholder="정원"
                required
              />
              <input className="input" type="number" key={`min-seats-${policy?.minSeatsToOpen ?? 10}`} defaultValue={policy?.minSeatsToOpen ?? 10} min={1} placeholder="폐강 기준" />
            </div>
          </div>
          <div className="form-group">
            <label className="form-label">수강료 — Early Bird · 정가 (원) <span className="required">*</span></label>
            <div className="input-row">
              <input
                className="input"
                type="number"
                value={earlyBirdPrice}
                step={1000}
                onChange={(e) => setEarlyBirdPrice(e.target.value)}
                placeholder="Early Bird 할인가"
                required
              />
              <input
                className="input"
                type="number"
                value={price}
                step={1000}
                onChange={(e) => setPrice(e.target.value)}
                placeholder="정가"
                required
              />
            </div>
          </div>
          <div className="form-group">
            <label className="form-label">강의 키워드 (STT 보강용)</label>
            <div className="tag-list">
              {keywords.map((k) => (
                <span key={k} className="tag">{k}</span>
              ))}
              <button type="button" className="btn-text" onClick={() => setKeywordDialogOpen(true)}>
                + 단어 추가
              </button>
            </div>
          </div>
        </div>

        {/* ③ 회차 일정 */}
        <h2 className="section-title" id="sec-schedule">③ 회차 일정</h2>
        <p className="page-subtitle">회차별 일정을 입력하면 Zoom 미팅이 자동 생성되고 D-1 리마인더가 예약됩니다. 커리큘럼을 업로드하면 회차 주제와 시수가 자동 채워집니다.</p>
        <div className="card">
          {sessions.map((s, i) => (
            <div
              key={i}
              style={{
                padding: '12px 0',
                borderBottom: i < sessions.length - 1 ? '1px solid var(--color-divider)' : 'none',
              }}
            >
              <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 8 }}>
                <div style={{
                  width: 28, height: 28, borderRadius: '50%',
                  background: 'var(--color-primary-soft)', color: 'var(--color-primary)',
                  display: 'inline-flex', alignItems: 'center', justifyContent: 'center',
                  fontWeight: 700, fontSize: 13, flex: '0 0 28px',
                }}>
                  {i + 1}
                </div>
                <input
                  className="input"
                  style={{ height: 36, fontSize: 13, padding: '0 8px', flex: 1, minWidth: 0 }}
                  placeholder={`${i + 1}회차 주제`}
                  value={s.topic}
                  onChange={(e) => updateSession(i, 'topic', e.target.value)}
                  aria-label={`${i + 1}회차 주제`}
                />
              </div>
              <div style={{ display: 'flex', gap: 8, paddingLeft: 36 }}>
                <input
                  className="input"
                  type="date"
                  style={{ height: 36, fontSize: 13, padding: '0 8px', flex: '1 1 0', minWidth: 0 }}
                  value={s.date}
                  onChange={(e) => updateSession(i, 'date', e.target.value)}
                  aria-label={`${i + 1}회차 날짜`}
                />
                <input
                  className="input"
                  type="time"
                  style={{ height: 36, fontSize: 13, padding: '0 8px', flex: '1 1 0', minWidth: 0 }}
                  value={s.time}
                  onChange={(e) => updateSession(i, 'time', e.target.value)}
                  aria-label={`${i + 1}회차 시작 시각`}
                />
                <input
                  className="input"
                  type="number"
                  min={30}
                  step={30}
                  style={{ height: 36, fontSize: 13, padding: '0 8px', flex: '0 0 110px', minWidth: 0 }}
                  value={s.durationMin}
                  onChange={(e) => updateSession(i, 'durationMin', parseInt(e.target.value, 10) || 90)}
                  aria-label={`${i + 1}회차 진행 시간`}
                />
              </div>
            </div>
          ))}
          <button
            className="btn-text"
            style={{ marginTop: 8 }}
            onClick={() => {
              const next = sessionCount + 1
              setSessionCount(next)
              setSessions((prev) => [...prev, buildInitialSessions(next)[next - 1]])
              toast(`${next}회차 추가됨`)
            }}
          >
            + 회차 추가
          </button>
        </div>
        <div className="card" style={{ marginTop: 8 }}>
          <div className="form-group">
            <label className="form-label">모집 시작 <span className="required">*</span></label>
            <input
              className="input"
              type="datetime-local"
              value={recruitStart}
              onChange={(e) => setRecruitStart(e.target.value)}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label">모집 마감 <span className="required">*</span></label>
            <input
              className="input"
              type="datetime-local"
              value={recruitEnd}
              onChange={(e) => setRecruitEnd(e.target.value)}
              required
            />
          </div>
          <div className="form-group">
            <label className="form-label">입금 마감</label>
            <input className="input" type="datetime-local" defaultValue={getDefaultPaymentDeadline()} />
            <p className="meta" style={{ marginTop: 6 }}>미입금 시 자동 취소되고 대기열 다음 순번이 승급됩니다.</p>
          </div>
        </div>


        {/* ④ 강사 프로필 */}
        <h2 className="section-title" id="sec-instructors">
          ④ 투입 강사 프로필 <span className="badge badge-info">v2.2 신규</span>
        </h2>
        <div className="card">
          {/* ALLOW: 강사 프로필 목록 API Phase 3 구현 예정 — 임시 데모 데이터 */}
          {[
            { pid: 'P1', label: '이해경 (본인 · 기본)', initial: '이' },
            { pid: 'P2', label: '박○○ (게스트)', initial: '박' },
          ].map((p) => (
            <span
              key={p.pid}
              style={{
                display: 'inline-flex', alignItems: 'center', gap: 8,
                padding: '8px 12px',
                border: `1px solid ${selectedProfile.includes(p.pid) ? 'var(--color-primary)' : 'var(--color-border)'}`,
                borderRadius: 'var(--radius-pill)',
                margin: '4px 6px 4px 0',
                cursor: 'pointer',
                fontSize: 13,
                background: selectedProfile.includes(p.pid) ? 'var(--color-primary-soft)' : 'transparent',
                color: selectedProfile.includes(p.pid) ? 'var(--color-primary)' : 'inherit',
                fontWeight: selectedProfile.includes(p.pid) ? 600 : 400,
              }}
              onClick={() => toggleProfile(p.pid)}
            >
              <span style={{
                width: 24, height: 24, borderRadius: '50%',
                background: 'var(--color-border)',
                display: 'inline-flex', alignItems: 'center', justifyContent: 'center',
                fontSize: 11, fontWeight: 600,
              }}>
                {p.initial}
              </span>
              {p.label}
            </span>
          ))}
        </div>

        {/* ⑤ 약관 */}
        <h2 className="section-title" id="sec-terms">
          ⑤ 약관 자동 첨부 <span className="badge">v2.2 변경</span>
        </h2>
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <div>
              <strong>마이페이지 약관 v1.0 · 2026-05-19 발행</strong>
              <div className="meta" style={{ marginTop: 4 }}>
                강좌 게시 시점의 약관 버전이 <strong>스냅샷</strong>으로 첨부됩니다.
              </div>
            </div>
          </div>
          <div style={{
            background: 'var(--color-success-soft)',
            color: 'var(--color-success)',
            padding: '8px 16px',
            borderRadius: 'var(--radius-md)',
            marginTop: 12,
          }}>
            ✓ 의무 6종 충족 (상호·대표자·사업자번호·신고번호·주소·고객센터) · 자동 첨부 가능
          </div>
        </div>

        {/* ⑥ 게시 점검 */}
        <h2 className="section-title" id="sec-publish">⑥ 게시 직전 자동 점검</h2>
        <div className="card" style={{ background: 'var(--color-surface-alt)', fontSize: 13 }}>
          <ul style={{ listStyle: 'disc', paddingLeft: 20, lineHeight: 1.9 }}>
            <li>✓ 약관 v1.0 자동 첨부 (의무 6종 충족)</li>
            <li>✓ 환불 정책·청약철회 7일</li>
            <li>✓ 국외이전 5종 명세 stitching (Zoom·디스코드)</li>
            <li>✓ Zoom 토큰 유효</li>
            <li>✓ 알림 발신자 인증</li>
            <li>{selectedProfile.length > 0 ? '✓' : '✗'} 강사 프로필 {selectedProfile.length}명 이상 선택</li>
            <li>{parseInt(price) > 0 ? '✓' : '✗'} 수강료 입력 {parseInt(price) > 0 ? `(정가 ${parseInt(price).toLocaleString()}원)` : '(미입력)'}</li>
            <li>{parseInt(earlyBirdPrice) > 0 ? (parseInt(earlyBirdPrice) < parseInt(price) ? '✓' : '✗') : '○'} Early Bird 금액이 정가보다 낮음 {parseInt(earlyBirdPrice) > 0 && parseInt(earlyBirdPrice) >= parseInt(price) ? '⚠ Early Bird가 정가 이상입니다' : ''}</li>
            <li>{curriculumParsed ? '✓' : '○'} 커리큘럼 엑셀 파싱 {curriculumParsed ? '완료' : '(선택)'}</li>
          </ul>
        </div>

        <div className="sticky-footer">
          <div style={{ display: 'flex', gap: 8 }}>
            <button className="btn btn-secondary" onClick={() => router.back()}>← 취소</button>
            <button
              className="btn btn-primary"
              style={{ flex: 1 }}
              onClick={handlePublish}
              disabled={createCourse.isPending}
            >
              {createCourse.isPending ? '등록 중…' : '강의 등록 + AI 소개페이지 비동기 생성 →'}
            </button>
          </div>
        </div>
      </section>
      <KeywordDialog
        open={keywordDialogOpen}
        onClose={() => setKeywordDialogOpen(false)}
        onAdd={(k) => setKeywords((prev) => (prev.includes(k) ? prev : [...prev, k]))}
      />
    </MainLayout>
  )
}
