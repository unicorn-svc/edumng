import { useMutation } from '@tanstack/react-query'
import { apiClient } from '@/services/api/client'
import { getServiceBaseUrl } from '@/services/api/config'

export interface FileUploadResponse {
  fileId: string
  objectKey: string
  size: number
}

export function useFileUpload() {
  return useMutation({
    mutationFn: async ({ file, category }: { file: File; category?: string }) => {
      const form = new FormData()
      form.append('file', file)
      if (category) form.append('category', category)
      const res = await apiClient.post<FileUploadResponse>(
        `${getServiceBaseUrl('edumng')}/files/upload`,
        form,
        { headers: { 'Content-Type': 'multipart/form-data' } },
      )
      return res.data
    },
  })
}
