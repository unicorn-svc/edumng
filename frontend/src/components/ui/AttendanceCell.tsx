type AttState = 1 | 0 | 2 | null

const ATT_MAP: Record<string, { cls: string; sym: string; label: string }> = {
  '1': { cls: 'att-present', sym: '🟢', label: '출석' },
  '0': { cls: 'att-absent', sym: '🔴', label: '결석' },
  '2': { cls: 'att-late', sym: '🟡', label: '지각' },
  null: { cls: 'att-upcoming', sym: '⚪', label: '예정' },
}

interface AttendanceCellProps {
  state: AttState
  sessionNo: number
}

export function AttendanceCell({ state, sessionNo }: AttendanceCellProps) {
  const key = state === null ? 'null' : String(state)
  const { cls, sym, label } = ATT_MAP[key] ?? ATT_MAP['null']
  return (
    <div
      className={`att-cell ${cls}`}
      role="img"
      aria-label={`${sessionNo}회차 ${label}`}
    >
      <span className="symbol" aria-hidden="true">{sym}</span>
      {sessionNo}회차<br />{label}
    </div>
  )
}
