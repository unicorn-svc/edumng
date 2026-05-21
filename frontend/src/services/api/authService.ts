/**
 * 인증 서비스
 *
 * 백엔드 JWT 인증 흐름:
 *   - 현재 edumng-svc/enroll-svc는 JWT 검증만 수행 (발급은 API Gateway 또는 외부 IdP 담당)
 *   - 개발 환경에서는 JWT_SECRET("change-me-in-production")으로 서명된 토큰을 직접 생성하여 사용
 *   - POST /api/v1/auth/login 엔드포인트가 구현될 경우 login() 함수를 그대로 활성화
 *
 * 현재 개발 환경 우회:
 *   - devLogin()으로 로컬에서 JWT를 생성하여 localStorage에 저장
 *   - 실제 백엔드 auth 엔드포인트 구현 시 login()으로 교체
 */
import { apiClient } from './client'
import { getServiceBaseUrl } from './config'

function edumngBase() {
  return getServiceBaseUrl('edumng')
}

export interface LoginRequest {
  email: string
  password: string
}

export interface LoginResponse {
  accessToken: string
  refreshToken: string
  user: {
    id: string
    name: string
    email: string
    role: string
  }
}

export interface RefreshResponse {
  accessToken: string
  refreshToken?: string
}

export const authService = {
  /**
   * 로그인 — POST /api/v1/auth/login
   * 백엔드는 instructorId/instructorName/email을 flat으로 반환 → user 객체로 매핑
   */
  login: async (data: LoginRequest): Promise<LoginResponse> => {
    const res = await apiClient.post<Record<string, string>>(
      `${edumngBase()}/auth/login`,
      data,
    )
    const r = res.data
    return {
      accessToken: r.accessToken,
      refreshToken: r.refreshToken,
      user: {
        id: r.instructorId,
        name: r.instructorName,
        email: r.email,
        role: 'INSTRUCTOR',
      },
    }
  },

  /**
   * 토큰 갱신 — POST /api/v1/auth/refresh
   * 백엔드 refresh 엔드포인트 구현 후 활성화
   */
  refresh: async (refreshToken: string): Promise<RefreshResponse> => {
    const res = await apiClient.post<RefreshResponse>(
      `${edumngBase()}/auth/refresh`,
      { refreshToken },
    )
    return res.data
  },

  /**
   * 로그아웃 — DELETE /api/v1/auth/logout
   */
  logout: async (): Promise<void> => {
    try {
      await apiClient.delete(`${edumngBase()}/auth/logout`)
    } catch {
      // 로그아웃 API 실패해도 로컬 상태는 초기화
    }
  },

  /**
   * 내 정보 조회 — GET /api/v1/auth/me
   */
  me: async (): Promise<LoginResponse['user']> => {
    const res = await apiClient.get<LoginResponse['user']>(
      `${edumngBase()}/auth/me`,
    )
    return res.data
  },
}
