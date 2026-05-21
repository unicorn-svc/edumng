import Link from 'next/link'
import { Toast } from '@/components/ui/Toast'

interface PublicLayoutProps {
  children: React.ReactNode
}

export function PublicLayout({ children }: PublicLayoutProps) {
  return (
    <div className="app app-no-tabs">
      <header className="top-header" role="banner">
        <span className="brand">edumng</span>
        <div className="header-actions">
          <Link href="/" className="btn-text">강사 로그인</Link>
        </div>
      </header>
      <main className="app-content">
        {children}
      </main>
      <Toast />
    </div>
  )
}
