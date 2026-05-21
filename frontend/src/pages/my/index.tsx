import { useState } from 'react'
import { useRouter } from 'next/router'
import { MainLayout } from '@/components/layout/MainLayout'
import { useInstructorSettings, useSaveTerms, useSaveEarlyBirdRatio } from '@/hooks/useStudent'
import { useToast } from '@/store/toastStore'
import { useAuth } from '@/hooks/useAuth'
import { useAuthStore } from '@/store/authStore'
import { useCredentialStatus, useUpdateCredential } from '@/hooks/useCredentialStatus'
import { useOperationalPolicy, useSaveOperationalPolicy } from '@/hooks/useOperationalPolicy'

export default function MyPage() {
  const router = useRouter()
  const toast = useToast()
  const { instructorId } = useAuth()
  const logout = useAuthStore((s) => s.logout)

  async function handleLogout() {
    try {
      await logout()
    } finally {
      router.replace('/login')
    }
  }
  const { data: settings } = useInstructorSettings(instructorId ?? '')
  const { data: credentialStatus } = useCredentialStatus(instructorId ?? '')
  const updateCredential = useUpdateCredential(instructorId ?? '')
  const { data: policy } = useOperationalPolicy(instructorId ?? '')
  const savePolicy = useSaveOperationalPolicy(instructorId ?? '')
  const saveTerms = useSaveTerms(instructorId ?? '')
  const saveEarlyBird = useSaveEarlyBirdRatio(instructorId ?? '')

  const [ebRatio, setEbRatio] = useState(30)
  const ebSeats = Math.floor(20 * ebRatio / 100)

  function handleSaveTerms() {
    saveTerms.mutate(
      {
        businessName: settings?.businessName ?? '',
        representative: settings?.representative ?? '',
      },
      { onSuccess: () => toast('약관 저장됨 · 버전 1.1 적재 · 영향 강좌 3개에 변경 이력 기록') }
    )
  }

  function handleSaveEarlyBird() {
    saveEarlyBird.mutate(ebRatio, {
      onSuccess: () => toast(`Early Bird 할인 기준 저장됨 · 모집인원의 ${ebRatio}%`),
    })
  }

  return (
    <MainLayout>
      <section className="page-section">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <h1 className="page-title">마이</h1>
          <button className="btn btn-secondary btn-sm" onClick={handleLogout}>로그아웃</button>
        </div>

        <div className="card" style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
          <span className="avatar" style={{ width: 48, height: 48, fontSize: 20 }}>이</span>
          <div>
            <strong>{settings?.name ?? '-'}</strong><br />
            <span className="meta">
              {settings?.email ?? '-'} · {settings?.planName ?? '-'} 플랜
              {settings?.planExpiry ? ` (~${settings.planExpiry})` : ''}
            </span>
          </div>
        </div>

        <h2 className="section-title">자격증명 연동</h2>
        <ul>
          {(credentialStatus?.items ?? []).map((item) => {
            const connected = item.status === 'CONNECTED'
            return (
              <li key={item.type} className="list-row">
                <div className="row-body">
                  <div className="row-title">{item.label}</div>
                  <div className="meta">{item.detail}</div>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  <span className={`badge ${connected ? 'badge-success' : 'badge-neutral'}`}>
                    {connected ? '✓ 연결됨' : '미연결'}
                  </span>
                  <button
                    className={`btn btn-sm ${connected ? 'btn-secondary' : 'btn-primary'}`}
                    disabled={updateCredential.isPending}
                    onClick={() => updateCredential.mutate(
                      { type: item.type, connected: !connected },
                      { onSuccess: () => toast(connected ? `${item.label} 해제됨` : `${item.label} 연동됨`) }
                    )}
                  >
                    {connected ? '해제' : '연동'}
                  </button>
                </div>
              </li>
            )
          })}
          {(credentialStatus?.items?.length ?? 0) === 0 && (
            <li className="meta" style={{ padding: 16, textAlign: 'center' }}>불러오는 중...</li>
          )}
        </ul>

        <h2 className="section-title">브랜드 자산</h2>
        <div className="card">
          <div className="meta">로고·서명이 모든 수료증·소개페이지에 자동 반영됩니다.</div>
          <button className="btn btn-secondary btn-sm" style={{ marginTop: 8 }} onClick={() => toast('파일 업로드 다이얼로그')}>
            변경
          </button>
        </div>

        {/* Early Bird 할인 기준 */}
        <h2 className="section-title">
          Early Bird 할인 기준 <span className="badge badge-info">v2.2 신규</span>
        </h2>
        <div className="card">
          <div className="meta" style={{ marginBottom: 8 }}>
            강좌마다 다시 설정하지 않도록 모집인원 대비 <strong>Early Bird 할인가 적용 비율</strong>을 한 번 등록합니다.<br />
            예) 30%로 설정 시 정원 20명 강좌는 <strong>먼저 신청한 6명까지 Early Bird 할인가</strong>가 적용됩니다.
          </div>
          <div className="form-group">
            <label className="form-label" htmlFor="eb-ratio">
              Early Bird 적용 비율 (모집인원의 %) <span style={{ color: 'var(--color-error)' }}>*</span>
            </label>
            <div className="input-row" style={{ alignItems: 'center' }}>
              <input
                id="eb-ratio"
                className="input"
                type="number"
                value={ebRatio}
                min={0}
                max={100}
                step={5}
                style={{ maxWidth: 120 }}
                onChange={(e) => setEbRatio(parseInt(e.target.value) || 0)}
              />
              <span className="meta">%</span>
            </div>
            <p className="meta" style={{ marginTop: 6 }}>
              정원 20명 기준 적용 인원: <strong>{ebSeats}명</strong> (소수점은 내림 처리)
            </p>
          </div>
          <div style={{
            background: 'var(--color-success-soft)', color: 'var(--color-success)',
            padding: '8px 16px', borderRadius: 'var(--radius-md)', marginTop: 8,
          }}>
            ✓ 강좌 등록 시 정원 × Early Bird 비율로 할인 적용 인원 자동 계산
          </div>
          <button className="btn btn-primary btn-sm" style={{ marginTop: 12 }} onClick={handleSaveEarlyBird}>
            저장
          </button>
        </div>

        {/* 약관·통신판매업 정보 */}
        <h2 className="section-title">
          약관·통신판매업 정보 <span className="badge badge-info">v2.2 신규</span>
        </h2>
        <div className="card">
          <div className="meta" style={{ marginBottom: 8 }}>
            강좌를 만들 때마다 약관을 입력하지 않도록 마이페이지에서 사전 등록합니다.<br />
            강좌 생성 시점의 <strong>약관 버전이 스냅샷으로 자동 첨부</strong>됩니다.
          </div>

          <div className="form-group">
            <label className="form-label">상호 · 대표자명 · 사업자등록번호 <span style={{ color: 'var(--color-error)' }}>*</span></label>
            <div className="input-row">
              <input className="input" value={settings?.businessName ?? ''} readOnly style={{ background: 'var(--color-surface)' }} />
              <input className="input" value={settings?.representative ?? ''} readOnly style={{ background: 'var(--color-surface)' }} />
            </div>
            <input className="input" value={settings?.businessRegNo ?? ''} readOnly style={{ background: 'var(--color-surface)', marginTop: 6 }} />
          </div>

          <div className="form-group">
            <label className="form-label">통신판매업 신고번호 <span style={{ color: 'var(--color-error)' }}>*</span></label>
            <input
              className="input"
              key={`ecomReg-${settings?.ecommerceRegNo ?? ''}`}
              defaultValue={settings?.ecommerceRegNo ?? ''}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label">사업장 주소 <span style={{ color: 'var(--color-error)' }}>*</span></label>
            <input
              className="input"
              key={`addr-${settings?.address ?? ''}`}
              defaultValue={settings?.address ?? ''}
              required
            />
          </div>

          <div className="form-group">
            <label className="form-label">고객센터 (전화 · 이메일) <span style={{ color: 'var(--color-error)' }}>*</span></label>
            <div className="input-row">
              <input className="input" type="tel" defaultValue={settings?.contactPhone ?? ''} placeholder="전화" />
              <input className="input" type="email" defaultValue={settings?.contactEmail ?? ''} placeholder="이메일" />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">환불 정책 <span style={{ color: 'var(--color-error)' }}>*</span></label>
            <select
              className="select"
              value={policy?.refundPolicy ?? 'DIGITAL_7DAYS'}
              onChange={(e) =>
                savePolicy.mutate({
                  sessionDurationMin: policy?.sessionDurationMin ?? 90,
                  minSeatsToOpen: policy?.minSeatsToOpen ?? 10,
                  refundPolicy: e.target.value,
                  paymentDeadlineDays: policy?.paymentDeadlineDays ?? 2,
                })
              }
            >
              <option value="DIGITAL_7DAYS">디지털 콘텐츠 7일 (법정 기본)</option>
              <option value="STRICT_NO_REFUND">환불 불가 (강의 시작 후)</option>
              <option value="PARTIAL_50PCT">강의 시작 D-1까지 50% 환불</option>
            </select>
            <label className="check-row" style={{ marginTop: 8 }}>
              <input type="checkbox" defaultChecked /> 강의 시작 D-3까지 전액 환불
            </label>
            <label className="check-row">
              <input type="checkbox" defaultChecked /> 강의 시작 D-1까지 50% 환불
            </label>
          </div>

          <div style={{
            background: 'var(--color-success-soft)', color: 'var(--color-success)',
            padding: '8px 16px', borderRadius: 'var(--radius-md)', marginTop: 12,
          }}>
            ✓ 의무 6종 모두 충족 · 강좌 자동 첨부 가능
          </div>

          <div style={{ display: 'flex', gap: 8, marginTop: 12 }}>
            <button className="btn btn-primary btn-sm" onClick={handleSaveTerms} disabled={saveTerms.isPending}>
              저장 (버전 1.1로 적재)
            </button>
            <button className="btn btn-secondary btn-sm" onClick={() => toast('약관 미리보기 모달')}>
              미리보기
            </button>
          </div>
        </div>

        <div className="card" style={{ marginTop: 8 }}>
          <strong style={{ fontSize: 13 }}>약관 변경 이력</strong>
          {[
            { ver: 'v1.0 · 2026-05-19 작성 · 현재 적용', courses: '영향 강좌 3개' },
            { ver: 'v0.9 · 2026-05-01 (초안)', courses: '미발행' },
          ].map((t) => (
            <div key={t.ver} style={{
              display: 'flex', justifyContent: 'space-between', padding: '8px 0',
              borderBottom: '1px dashed var(--color-divider)', fontSize: 13,
            }}>
              <span>{t.ver}</span>
              <span className="meta">{t.courses}</span>
            </div>
          ))}
        </div>

        {/* 강사 프로필 */}
        <h2 className="section-title">
          강사 프로필 <span className="badge badge-info">v2.2 신규</span>
        </h2>
        <p className="meta" style={{ marginBottom: 8 }}>
          강좌 소개페이지에 자동으로 포함될 강사 프로필을 미리 등록합니다.
        </p>

        {[
          {
            initial: '이', name: '이해경 (YET)', badge: '본인 · 기본', badgeVariant: 'success',
            meta: '총 경력 29년+ · 강의 평균 만족도 96.3 / 100',
            quote: '"기획부터 배포까지 디테일한 부분을 모두 배울 수 있어서 매우 큰 도움이 되었습니다" — K은행 신입행원 부트캠프',
          },
          {
            initial: '박', name: '박○○ (게스트)', badge: '외주 · 게스트', badgeVariant: 'neutral',
            meta: '맥킨지 출신 도메인 컨설턴트 · 시즌 2 게스트 강사',
            quote: null,
          },
        ].map((p) => (
          <div key={p.name} style={{
            border: '1px solid var(--color-border)', borderRadius: 'var(--radius-lg)',
            padding: 'var(--space-md)', marginBottom: 'var(--space-sm)',
          }}>
            <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
              <span style={{
                width: 56, height: 56, borderRadius: '50%',
                background: 'var(--color-primary-soft)',
                display: 'inline-flex', alignItems: 'center', justifyContent: 'center',
                fontWeight: 700, color: 'var(--color-primary)', fontSize: 20,
              }}>
                {p.initial}
              </span>
              <div style={{ flex: 1 }}>
                <strong>{p.name}</strong> <span className={`badge badge-${p.badgeVariant}`}>{p.badge}</span>
                <div className="meta" style={{ fontSize: 13, marginTop: 6 }}>{p.meta}</div>
              </div>
              <button className="btn-text" onClick={() => toast('프로필 편집 모달')}>편집</button>
            </div>
            {p.quote && (
              <div className="card" style={{ marginTop: 8, fontSize: 12, background: 'var(--color-surface-alt)' }}>
                🗨️ {p.quote}
              </div>
            )}
          </div>
        ))}
        <button className="btn btn-secondary btn-block" style={{ marginTop: 8 }} onClick={() => toast('새 강사 프로필 등록 모달')}>
          + 강사 프로필 추가
        </button>

        {/* AI 사용량 */}
        <h2 className="section-title">AI 사용량</h2>
        <div className="card">
          <div>이번 달: {(settings?.aiUsageKrw ?? 0).toLocaleString()}원 / 한도 {(settings?.aiLimitKrw ?? 0).toLocaleString()}원 ({(settings?.aiLimitKrw ?? 0) > 0 ? Math.round((settings?.aiUsageKrw ?? 0) / (settings?.aiLimitKrw ?? 1) * 100) : 0}%)</div>
          <div className="progress" style={{ marginTop: 8 }}>
            <div className="bar" style={{ width: `${(settings?.aiLimitKrw ?? 0) > 0 ? Math.round((settings?.aiUsageKrw ?? 0) / (settings?.aiLimitKrw ?? 1) * 100) : 0}%` }} />
          </div>
        </div>

        {/* 추천 코드 */}
        <h2 className="section-title">추천 코드</h2>
        <div className="card">
          추천 코드: <strong>{settings?.referralCode ?? '-'}</strong> · 가입 {settings?.referralCount ?? 0}명 · 보상 {(settings?.referralRewardKrw ?? 0).toLocaleString()}원
          <div style={{ marginTop: 8 }}>
            <button
              className="btn btn-secondary btn-sm"
              onClick={async () => {
                const code = settings?.referralCode
                if (!code) {
                  toast('추천 코드가 없습니다')
                  return
                }
                try {
                  await navigator.clipboard.writeText(code)
                  toast('추천 코드 복사됨')
                } catch {
                  toast('복사에 실패했습니다')
                }
              }}
            >
              코드 복사
            </button>
          </div>
        </div>
      </section>
    </MainLayout>
  )
}
