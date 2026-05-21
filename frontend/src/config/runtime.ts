interface RuntimeConfig {
  API_GROUP: string
  [key: string]: string
}

export function getRuntimeConfig(): RuntimeConfig {
  return (window as any).__runtime_config__ ?? { API_GROUP: '/api/v1' }
}

export function getServiceHost(serviceName: string): string {
  return getRuntimeConfig()[`${serviceName.toUpperCase()}_HOST`] ?? ''
}
