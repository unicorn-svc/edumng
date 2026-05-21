import { create } from 'zustand'

interface ToastState {
  message: string
  visible: boolean
  show: (msg: string, ms?: number) => void
  hide: () => void
}

export const useToastStore = create<ToastState>((set) => ({
  message: '',
  visible: false,
  show: (message, ms = 3000) => {
    set({ message, visible: true })
    setTimeout(() => set({ visible: false }), ms)
  },
  hide: () => set({ visible: false }),
}))

export function useToast() {
  return useToastStore((s) => s.show)
}

export function Toast() {
  const { message, visible } = useToastStore()
  return (
    <div className={`toast ${visible ? 'show' : ''}`} role="status" aria-live="polite">
      {message}
    </div>
  )
}
