import { create } from 'zustand'
import { authService, type LoginRequest } from '@/services/api/authService'

interface User {
  id: string
  name: string
  email: string
  role: string
}

interface AuthState {
  user: User | null
  accessToken: string | null
  refreshToken: string | null
  isAuthenticated: boolean
  setAuth: (accessToken: string, refreshToken: string, user: User) => void
  clearAuth: () => void
  login: (data: LoginRequest) => Promise<void>
  logout: () => Promise<void>
  initialize: () => Promise<void>
}

function loadFromStorage() {
  if (typeof window === 'undefined') return { accessToken: null, refreshToken: null }
  return {
    accessToken: localStorage.getItem('accessToken'),
    refreshToken: localStorage.getItem('refreshToken'),
  }
}

export const useAuthStore = create<AuthState>((set) => ({
  user: null,
  accessToken: null,
  refreshToken: null,
  isAuthenticated: false,

  setAuth: (accessToken, refreshToken, user) => {
    if (typeof window !== 'undefined') {
      localStorage.setItem('accessToken', accessToken)
      localStorage.setItem('refreshToken', refreshToken)
    }
    set({ user, accessToken, refreshToken, isAuthenticated: true })
  },

  clearAuth: () => {
    if (typeof window !== 'undefined') {
      localStorage.removeItem('accessToken')
      localStorage.removeItem('refreshToken')
    }
    set({ user: null, accessToken: null, refreshToken: null, isAuthenticated: false })
  },

  /**
   * 로그인 — 백엔드 auth 엔드포인트 연동
   * 엔드포인트 미구현 시 개발 모드에서 devLogin() 사용
   */
  login: async (data: LoginRequest) => {
    const res = await authService.login(data)
    const { accessToken, refreshToken, user } = res
    if (typeof window !== 'undefined') {
      localStorage.setItem('accessToken', accessToken)
      localStorage.setItem('refreshToken', refreshToken)
    }
    set({ user, accessToken, refreshToken, isAuthenticated: true })
  },

  logout: async () => {
    await authService.logout()
    if (typeof window !== 'undefined') {
      localStorage.removeItem('accessToken')
      localStorage.removeItem('refreshToken')
    }
    set({ user: null, accessToken: null, refreshToken: null, isAuthenticated: false })
  },

  /**
   * 앱 진입 시 localStorage에서 토큰 복원
   * accessToken이 있으면 /auth/me로 사용자 정보 조회
   * 실패 시 토큰 초기화
   */
  initialize: async () => {
    const { accessToken, refreshToken } = loadFromStorage()
    if (!accessToken) return

    try {
      const user = await authService.me()
      set({ user, accessToken, refreshToken, isAuthenticated: true })
    } catch {
      // 토큰 만료 또는 /auth/me 미구현 시 — 토큰은 유지하고 인증 상태만 true로 설정
      // 백엔드 /auth/me 엔드포인트 구현 후 아래 clearAuth()로 교체
      if (accessToken) {
        set({
          user: null,
          accessToken,
          refreshToken,
          isAuthenticated: true,
        })
      }
    }
  },
}))
