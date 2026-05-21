import axios, { AxiosInstance, AxiosRequestConfig } from 'axios'
import { API_CONFIG, getServiceBaseUrl } from './config'

function createApiClient(config?: AxiosRequestConfig): AxiosInstance {
  const client = axios.create({ ...API_CONFIG, ...config })

  // 요청 인터셉터: 모든 요청에 JWT accessToken 자동 주입
  client.interceptors.request.use(
    (cfg) => {
      const token =
        typeof window !== 'undefined' ? localStorage.getItem('accessToken') : null
      if (token) cfg.headers.Authorization = `Bearer ${token}`
      return cfg
    },
    (error) => Promise.reject(error),
  )

  // 응답 인터셉터: 401 처리 및 refreshToken 기반 토큰 갱신
  let isRefreshing = false
  let refreshSubscribers: Array<(token: string) => void> = []

  function subscribeTokenRefresh(cb: (token: string) => void) {
    refreshSubscribers.push(cb)
  }

  function onTokenRefreshed(newToken: string) {
    refreshSubscribers.forEach((cb) => cb(newToken))
    refreshSubscribers = []
  }

  client.interceptors.response.use(
    (res) => {
      // ApiResponse 래퍼 { success: true, data: {...} } 자동 unwrap
      if (res.data && typeof res.data === 'object' && res.data.success === true && 'data' in res.data) {
        res.data = res.data.data
      }
      return res
    },
    async (error) => {
      const originalRequest = error.config

      // 403: 권한 없음 안내 (토큰 갱신 불필요)
      if (error.response?.status === 403) {
        if (typeof window !== 'undefined') {
          window.dispatchEvent(
            new CustomEvent('api:forbidden', { detail: error }),
          )
        }
        return Promise.reject(error)
      }

      // 401: 토큰 만료 → refreshToken으로 재발급 시도
      if (error.response?.status === 401 && !originalRequest?._retry) {
        originalRequest._retry = true

        if (isRefreshing) {
          // 이미 갱신 중이면 갱신 완료 후 원래 요청 재시도
          return new Promise((resolve) => {
            subscribeTokenRefresh((newToken) => {
              originalRequest.headers.Authorization = `Bearer ${newToken}`
              resolve(client(originalRequest))
            })
          })
        }

        isRefreshing = true

        try {
          const refreshToken =
            typeof window !== 'undefined'
              ? localStorage.getItem('refreshToken')
              : null

          if (!refreshToken) throw new Error('No refresh token')

          // POST /api/v1/auth/refresh 실제 호출 (apiClient 인터셉터 회피 위해 axios 직접 사용)
          const { data } = await axios.post(
            `${getServiceBaseUrl('edumng')}/auth/refresh`,
            { refreshToken },
          )
          const payload = data?.data ?? data
          const newAccessToken: string = payload.accessToken
          const newRefreshToken: string = payload.refreshToken ?? refreshToken
          if (typeof window !== 'undefined') {
            localStorage.setItem('accessToken', newAccessToken)
            localStorage.setItem('refreshToken', newRefreshToken)
          }

          onTokenRefreshed(newAccessToken)
          originalRequest.headers.Authorization = `Bearer ${newAccessToken}`
          return client(originalRequest)
        } catch {
          // 갱신 실패: 로컬 스토리지 초기화 후 로그인 리다이렉트
          if (typeof window !== 'undefined') {
            localStorage.removeItem('accessToken')
            localStorage.removeItem('refreshToken')
            window.location.href = '/login'
          }
          return Promise.reject(error)
        } finally {
          isRefreshing = false
        }
      }

      // 네트워크 에러
      if (!error.response && typeof window !== 'undefined') {
        window.dispatchEvent(new CustomEvent('api:network-error', { detail: error }))
      }

      return Promise.reject(error)
    },
  )

  return client
}

export const apiClient = createApiClient()
