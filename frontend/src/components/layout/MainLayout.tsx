import Link from 'next/link'
import { useRouter } from 'next/router'
import { Toast } from '@/components/ui/Toast'
import { useAuth } from '@/hooks/useAuth'

interface MainLayoutProps {
  children: React.ReactNode
}

const TABS = [
  { id: 'home', label: '홈', ic: '🏠', path: '/' },
  { id: 'courses', label: '강의', ic: '📖', path: '/courses' },
  { id: 'students', label: '수강생', ic: '👥', path: '/students' },
  { id: 'stats', label: '통계', ic: '📊', path: '/stats' },
  { id: 'my', label: '마이', ic: '👤', path: '/my' },
]

function resolveActiveTab(pathname: string): string {
  if (pathname === '/') return 'home'
  if (pathname.startsWith('/courses')) return 'courses'
  if (pathname.startsWith('/students')) return 'students'
  if (pathname.startsWith('/attendance')) return 'courses'
  if (pathname.startsWith('/stats')) return 'stats'
  if (pathname.startsWith('/reviews')) return 'stats'
  if (pathname.startsWith('/my')) return 'my'
  return ''
}

export function MainLayout({ children }: MainLayoutProps) {
  const router = useRouter()
  const { user } = useAuth()
  const activeTab = resolveActiveTab(router.pathname)

  return (
    <div className="app">
      <header className="top-header" role="banner">
        <Link href="/" className="brand" aria-label="홈으로 이동">
          edumng
        </Link>
        <div className="header-actions">
          <button className="icon-btn" aria-label="검색">🔍</button>
          <button className="icon-btn" aria-label="알림">
            <span aria-hidden="true">🔔</span>
            <span className="badge-dot" aria-hidden="true" />
          </button>
          <Link href="/my" className="icon-btn" aria-label="강사 메뉴">
            <span className="avatar">{user?.name?.charAt(0) ?? '이'}</span>
          </Link>
        </div>
      </header>

      <main className="app-content">
        {children}
      </main>

      <nav className="bottom-tabs" role="navigation" aria-label="주 메뉴">
        {TABS.map((t) => (
          <Link
            key={t.id}
            href={t.path}
            className={`tab ${activeTab === t.id ? 'active' : ''}`}
            aria-label={t.label}
            aria-current={activeTab === t.id ? 'page' : undefined}
          >
            <span className="ic" aria-hidden="true">{t.ic}</span>
            <span>{t.label}</span>
          </Link>
        ))}
      </nav>

      <Toast />
    </div>
  )
}
