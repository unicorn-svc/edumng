import { useState, useEffect } from 'react'
import { useRouter } from 'next/router'
import { useAuthStore } from '@/store/authStore'
import { useToast } from '@/store/toastStore'

export default function LoginPage() {
  const router = useRouter()
  const toast = useToast()
  const { isAuthenticated, login } = useAuthStore()

  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    if (isAuthenticated) {
      router.replace('/')
    }
  }, [isAuthenticated, router])

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault()
    if (!email || !password) {
      toast('이메일과 비밀번호를 입력하세요')
      return
    }
    setSubmitting(true)
    try {
      await login({ email, password })
      toast('로그인되었습니다')
      router.replace('/')
    } catch {
      toast('로그인에 실패했습니다. 이메일/비밀번호를 확인하세요')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="app">
      <main className="app-content" style={{ maxWidth: 400, margin: '0 auto', paddingTop: 48 }}>
        <section className="page-section">
          <h1 className="page-title" style={{ textAlign: 'center' }}>edumng 로그인</h1>
          <p className="page-subtitle" style={{ textAlign: 'center' }}>1인 강사를 위한 모집·출결·수료 통합 관리</p>

          <form onSubmit={handleSubmit} style={{ marginTop: 24 }}>
            <div className="form-group">
              <label className="form-label" htmlFor="email">이메일</label>
              <input
                id="email"
                type="email"
                className="input"
                required
                autoFocus
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="test@example.com"
              />
            </div>

            <div className="form-group">
              <label className="form-label" htmlFor="password">비밀번호</label>
              <input
                id="password"
                type="password"
                className="input"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="비밀번호"
              />
            </div>

            <button
              type="submit"
              className="btn btn-primary btn-block"
              disabled={submitting}
              style={{ marginTop: 16 }}
            >
              {submitting ? '로그인 중…' : '로그인'}
            </button>
          </form>
        </section>
      </main>
    </div>
  )
}
