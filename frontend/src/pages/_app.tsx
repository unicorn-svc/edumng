import { useEffect, useState } from 'react'
import type { AppProps } from 'next/app'
import { useRouter } from 'next/router'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { useAuthStore } from '@/store/authStore'
import '@/styles/global.css'

const queryClient = new QueryClient({
  defaultOptions: { queries: { staleTime: 1000 * 60 * 5, retry: 1 } },
})

// 인증 없이 접근 가능한 경로 (정규식 매칭)
const PUBLIC_ROUTES = [/^\/login$/, /^\/enroll\//, /^\/public\//]

function isPublic(path: string): boolean {
  return PUBLIC_ROUTES.some((re) => re.test(path))
}

export default function App({ Component, pageProps }: AppProps) {
  const router = useRouter()
  const [initialized, setInitialized] = useState(false)
  const isAuthenticated = useAuthStore((s) => s.isAuthenticated)

  useEffect(() => {
    useAuthStore.getState().initialize().finally(() => setInitialized(true))
  }, [])

  useEffect(() => {
    if (!initialized) return
    if (!isAuthenticated && !isPublic(router.pathname)) {
      router.replace('/login')
    }
  }, [initialized, isAuthenticated, router])

  return (
    <QueryClientProvider client={queryClient}>
      <Component {...pageProps} />
    </QueryClientProvider>
  )
}
