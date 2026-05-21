type BadgeVariant = 'success' | 'warning' | 'error' | 'info' | 'neutral'

const STATUS_MAP: Record<string, { variant: BadgeVariant; label: string }> = {
  open: { variant: 'success', label: '🟢 모집중' },
  progress: { variant: 'info', label: '🔵 진행중' },
  done: { variant: 'neutral', label: '⚪ 종료' },
  pending: { variant: 'warning', label: '🟡 대기' },
  paid: { variant: 'success', label: '🟢 입금완료' },
  refund: { variant: 'error', label: '🔴 환불진행' },
  completed: { variant: 'success', label: '🟢 수료' },
  'pending-payment': { variant: 'warning', label: '🟡 입금대기' },
  RESERVED: { variant: 'info', label: '🔵 신청완료' },
  CONFIRMED: { variant: 'success', label: '🟢 확정' },
  CANCELED: { variant: 'neutral', label: '⚪ 취소' },
  WAITLISTED: { variant: 'warning', label: '🟡 대기열' },
}

interface BadgeProps {
  variant?: BadgeVariant
  status?: string
  children?: React.ReactNode
  className?: string
}

export function Badge({ variant, status, children, className = '' }: BadgeProps) {
  let resolvedVariant = variant
  let resolvedLabel = children

  if (status && STATUS_MAP[status]) {
    resolvedVariant = STATUS_MAP[status].variant
    resolvedLabel = resolvedLabel ?? STATUS_MAP[status].label
  }

  const cls = `badge badge-${resolvedVariant ?? 'neutral'} ${className}`
  return <span className={cls}>{resolvedLabel}</span>
}

export function StatusBadge({ status }: { status: string }) {
  const mapped = STATUS_MAP[status]
  if (!mapped) return <span className="badge badge-neutral">{status}</span>
  return <span className={`badge badge-${mapped.variant}`}>{mapped.label}</span>
}
