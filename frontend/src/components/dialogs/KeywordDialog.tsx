import { useState } from 'react'

interface Props {
  open: boolean
  onClose: () => void
  onAdd: (keyword: string) => void
}

export function KeywordDialog({ open, onClose, onAdd }: Props) {
  const [value, setValue] = useState('')

  if (!open) return null

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    const trimmed = value.trim()
    if (!trimmed) return
    onAdd(trimmed)
    setValue('')
    onClose()
  }

  return (
    <div
      role="dialog"
      aria-modal="true"
      style={{
        position: 'fixed', inset: 0, background: 'rgba(0,0,0,0.5)',
        display: 'flex', alignItems: 'center', justifyContent: 'center', zIndex: 100,
      }}
      onClick={onClose}
    >
      <form
        onSubmit={handleSubmit}
        onClick={(e) => e.stopPropagation()}
        style={{
          background: 'var(--color-surface)', padding: 24, borderRadius: 8,
          minWidth: 320, maxWidth: '90vw', display: 'flex', flexDirection: 'column', gap: 12,
        }}
      >
        <h3 style={{ margin: 0 }}>키워드 추가</h3>
        <input
          className="input"
          autoFocus
          placeholder="예: Notion, Slack, AI"
          value={value}
          onChange={(e) => setValue(e.target.value)}
        />
        <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
          <button type="button" className="btn btn-secondary" onClick={onClose}>취소</button>
          <button type="submit" className="btn btn-primary" disabled={!value.trim()}>추가</button>
        </div>
      </form>
    </div>
  )
}
