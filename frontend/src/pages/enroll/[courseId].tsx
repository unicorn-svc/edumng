import { useState } from 'react'
import { useRouter } from 'next/router'
import { useSubmitEnrollment } from '@/hooks/useEnroll'
import { useToast } from '@/store/toastStore'
import { useCourseDetail } from '@/hooks/useCourse'

const CHANNELS = ['인스타', 'LinkedIn', 'YouTube', '티스토리', '메일', '기타']

const AGREEMENTS = [
  { key: 'privacyRequired', label: '이용약관 동의', required: true },
  { key: 'privacyInfo', label: '개인정보 수집·이용 동의', required: true },
  { key: 'digitalWithdraw', label: '디지털 콘텐츠 청약철회 안내', required: true },
  { key: 'refundPolicy', label: '결제·환불 정책 동의', required: true },
  { key: 'overseasZoom', label: '국외이전(Zoom·미국) 동의', required: true },
  { key: 'overseasDiscord', label: '국외이전(디스코드·미국) 동의', required: true },
  { key: 'liveRecording', label: '라이브 녹화·STT 활용 동의 (선택)', required: false },
  { key: 'contentUse', label: '발언 콘텐츠 활용 동의 (선택)', required: false },
  { key: 'marketing', label: '마케팅 정보 수신 동의 (선택)', required: false },
]

export default function EnrollPage() {
  const router = useRouter()
  const { courseId } = router.query as { courseId: string }
  const toast = useToast()
  const submitEnrollment = useSubmitEnrollment()
  const { data: courseDetail } = useCourseDetail(courseId)

  const [step, setStep] = useState(1)
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [phone, setPhone] = useState('')
  const [birthYear, setBirthYear] = useState('')
  const [channel, setChannel] = useState<string[]>([])
  const [discordId, setDiscordId] = useState('')
  const [agreed, setAgreed] = useState<Record<string, boolean>>({})

  const requiredAgreements = AGREEMENTS.filter((a) => a.required).map((a) => a.key)
  const allRequiredAgreed = requiredAgreements.every((k) => agreed[k])

  function toggleChannel(ch: string) {
    setChannel((prev) => prev.includes(ch) ? prev.filter((c) => c !== ch) : [...prev, ch])
  }

  function handleStep1Submit(e: React.FormEvent) {
    e.preventDefault()
    setStep(2)
    requestAnimationFrame(() => {
      document.getElementById('step2')?.scrollIntoView({ behavior: 'smooth' })
    })
  }

  function handleFinish() {
    if (!allRequiredAgreed) {
      toast('필수 동의 항목을 모두 체크해 주세요')
      return
    }
    submitEnrollment.mutate(
      {
        courseId: courseId ?? '',
        studentName: name,
        studentEmail: email,
        phone,
        depositorName: name,
        birthYear: birthYear ? parseInt(birthYear) : undefined,
        referralChannel: channel[0],
        discordId: discordId || undefined,
        agreements: {
          privacyRequired: !!agreed['privacyRequired'],
          refundPolicy: !!agreed['refundPolicy'],
          liveRecording: !!agreed['liveRecording'],
          marketing: !!agreed['marketing'],
        },
      },
      {
        onSuccess: () => {
          toast('신청 완료 · 입금 안내 메일·SMS 발송됨')
          if (courseId) router.push(`/public/courses/${courseId}`)
        },
        onError: () => toast('신청에 실패했습니다. 다시 시도해 주세요.'),
      }
    )
  }

  return (
    <div className="app">
      <header style={{
        position: 'sticky', top: 0, zIndex: 10,
        background: 'var(--color-bg)',
        borderBottom: '1px solid var(--color-divider)',
        padding: 'var(--space-sm) var(--space-md)',
      }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
          <button className="btn-text" onClick={() => router.back()}>← 뒤로</button>
          <strong>신청</strong>
          <span className="badge badge-info">
            좌석 {courseDetail?.enrolledCount ?? '-'}/{courseDetail?.capacity ?? '-'}
          </span>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 4, marginBottom: 8 }}>
          {[1, 2, 3].map((s, i) => (
            <>
              <span key={`dot-${s}`} style={{
                width: 12, height: 12, borderRadius: '50%',
                background: step >= s ? 'var(--color-primary)' : 'var(--color-border)',
              }} />
              {i < 2 && <span key={`line-${s}`} style={{ flex: 1, height: 2, background: 'var(--color-border)', maxWidth: 24 }} />}
            </>
          ))}
        </div>
        <div style={{ display: 'flex', gap: 32, fontSize: 13, color: 'var(--color-text-secondary)' }}>
          <span style={{ color: step >= 1 ? 'var(--color-primary)' : undefined, fontWeight: step >= 1 ? 600 : 400 }}>정보</span>
          <span style={{ color: step >= 2 ? 'var(--color-primary)' : undefined, fontWeight: step >= 2 ? 600 : 400 }}>동의</span>
          <span style={{ color: step >= 3 ? 'var(--color-primary)' : undefined, fontWeight: step >= 3 ? 600 : 400 }}>완료</span>
        </div>
      </header>

      <main className="app-content">
        <section className="page-section">
          <h2 className="section-title" style={{ marginTop: 0 }}>Step 1. 기본 정보</h2>
          <form onSubmit={handleStep1Submit}>
            <div className="form-group">
              <label className="form-label" htmlFor="ename">이름 <span style={{ color: 'var(--color-error)' }}>*</span></label>
              <input
                id="ename" className="input" required
                value={name} onChange={(e) => setName(e.target.value)}
              />
            </div>
            <div className="form-group">
              <label className="form-label" htmlFor="eemail">이메일 <span style={{ color: 'var(--color-error)' }}>*</span></label>
              <input
                id="eemail" className="input" type="email" required
                value={email} onChange={(e) => setEmail(e.target.value)}
              />
            </div>
            <div className="form-group">
              <label className="form-label" htmlFor="ephone">연락처 <span style={{ color: 'var(--color-error)' }}>*</span></label>
              <input
                id="ephone" className="input" type="tel" placeholder="010-" required
                value={phone} onChange={(e) => setPhone(e.target.value)}
              />
            </div>
            <div className="form-group">
              <label className="form-label" htmlFor="ebirth">
                생년 <span style={{ fontSize: 11, color: 'var(--color-text-tertiary)' }}>(만 13세 미만 가입 차단)</span>
              </label>
              <input
                id="ebirth" className="input" type="number"
                placeholder="YYYY" min={1930} max={2013}
                value={birthYear} onChange={(e) => setBirthYear(e.target.value)}
              />
            </div>
            <div className="form-group">
              <label className="form-label">유입 채널 (선택)</label>
              <div className="chip-row">
                {CHANNELS.map((ch) => (
                  <button
                    key={ch}
                    type="button"
                    className={`chip ${channel.includes(ch) ? 'active' : ''}`}
                    onClick={() => toggleChannel(ch)}
                  >
                    {ch}
                  </button>
                ))}
              </div>
            </div>
            <div className="form-group">
              <label className="form-label" htmlFor="edisc">디스코드 ID (선택)</label>
              <input
                id="edisc" className="input" placeholder="user#1234"
                value={discordId} onChange={(e) => setDiscordId(e.target.value)}
              />
            </div>

            <div style={{
              display: 'flex', gap: 8, alignItems: 'flex-start',
              padding: 'var(--space-md)',
              background: 'var(--color-info-soft)',
              borderRadius: 'var(--radius-lg)',
              marginBottom: 'var(--space-md)',
            }}>
              <span aria-hidden="true">⏱</span>
              <div>좌석은 <strong>5분간 점유</strong>됩니다. 동의 단계까지 완료해 주세요.</div>
            </div>

            <div className="sticky-footer">
              <button className="btn btn-primary btn-block" type="submit">다음 (동의 →)</button>
            </div>
          </form>

          {step >= 2 && (
            <section id="step2" style={{ marginTop: 16 }}>
              <h2 className="section-title">Step 2. 동의</h2>
              <div className="card">
                {AGREEMENTS.map((ag) => (
                  <label key={ag.key} className="check-row">
                    <input
                      type="checkbox"
                      checked={!!agreed[ag.key]}
                      onChange={(e) => setAgreed((prev) => ({ ...prev, [ag.key]: e.target.checked }))}
                    />
                    {ag.label}
                    {ag.required && <span className="check-required">필수</span>}
                  </label>
                ))}
              </div>
              <button
                className="btn btn-primary btn-block"
                onClick={handleFinish}
                disabled={submitEnrollment.isPending || !allRequiredAgreed}
              >
                {submitEnrollment.isPending ? '신청 중…' : '신청 완료 → 입금 안내 받기'}
              </button>
            </section>
          )}
        </section>
      </main>
    </div>
  )
}
