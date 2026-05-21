import { useQuery } from '@tanstack/react-query'
import { apiClient } from '@/services/api/client'
import { getServiceBaseUrl } from '@/services/api/config'

export interface NotificationItem {
  notificationId: string
  title: string
  channel: string
  status: string
  sentAt: string
}

export interface NotificationHistoryResponse {
  studentId: string
  courseId?: string
  items: NotificationItem[]
}

export function useNotificationHistory(studentId: string, courseId?: string) {
  return useQuery({
    queryKey: ['notificationHistory', studentId, courseId] as const,
    queryFn: async () => {
      const res = await apiClient.get<NotificationHistoryResponse>(
        `${getServiceBaseUrl('enroll')}/students/${studentId}/notifications`,
        { params: courseId ? { courseId } : {} },
      )
      return res.data
    },
    enabled: !!studentId,
  })
}
