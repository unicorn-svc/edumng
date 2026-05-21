import { useAuthStore } from '@/store/authStore'

export function useAuth() {
  const { user, isAuthenticated } = useAuthStore()
  return { user, instructorId: user?.id ?? null, isAuthenticated }
}
