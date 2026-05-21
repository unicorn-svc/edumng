import { getRuntimeConfig } from '@/config/runtime'

export const API_CONFIG = {
  timeout: 10_000,
  headers: { 'Content-Type': 'application/json' },
}

export function getServiceBaseUrl(serviceName: string): string {
  const config = getRuntimeConfig()
  const host = config[`${serviceName.toUpperCase()}_HOST`] ?? 'http://localhost:4010'
  return `${host}${config.API_GROUP}`
}
