import { useRouter } from 'next/router'
import { Toast } from '@/components/ui/Toast'

interface WizardStep {
  label: string
}

interface WizardLayoutProps {
  children: React.ReactNode
  title: string
  steps?: WizardStep[]
  currentStep?: number
  onSaveDraft?: () => void
}

export function WizardLayout({
  children,
  title,
  steps,
  currentStep = 0,
  onSaveDraft,
}: WizardLayoutProps) {
  const router = useRouter()

  return (
    <div className="app app-no-tabs">
      <header className="wizard-header">
        <div className="wizard-back">
          <button className="btn-text" onClick={() => router.back()}>
            ← 이전
          </button>
          <strong>{title}</strong>
          {onSaveDraft ? (
            <button className="btn-text" onClick={onSaveDraft}>
              임시저장
            </button>
          ) : (
            <span />
          )}
        </div>
        {steps && steps.length > 0 && (
          <>
            <div
              className="stepper"
              role="progressbar"
              aria-valuenow={currentStep + 1}
              aria-valuemin={1}
              aria-valuemax={steps.length}
            >
              {steps.map((_, i) => (
                <span key={i}>
                  <span
                    className={`dot ${i < currentStep ? 'done' : i === currentStep ? 'active' : ''}`}
                  />
                  {i < steps.length - 1 && <span className="line" />}
                </span>
              ))}
            </div>
            <div
              style={{
                display: 'flex',
                gap: 32,
                fontSize: 13,
                color: 'var(--color-text-secondary)',
              }}
            >
              {steps.map((s, i) => (
                <span
                  key={i}
                  style={
                    i === currentStep
                      ? { color: 'var(--color-primary)', fontWeight: 600 }
                      : {}
                  }
                >
                  {s.label}
                </span>
              ))}
            </div>
          </>
        )}
      </header>
      <main className="app-content">{children}</main>
      <Toast />
    </div>
  )
}
