export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
  ) {
    super(message)
  }
}
export async function api<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch('/api' + path, {
    credentials: 'same-origin',
    ...init,
    headers: { 'Content-Type': 'application/json', ...init?.headers },
  })
  let data: any
  try {
    data = await response.json()
  } catch {
    data = null
  }
  if (!response.ok) {
    if (response.status === 401 && path !== '/auth/login' && path !== '/auth/me')
      window.dispatchEvent(new Event('xuetu-unauthorized'))
    throw new ApiError(response.status, data?.message || '服务请求失败，请稍后重试')
  }
  return data as T
}
export const post = <T>(path: string, body?: unknown) =>
  api<T>(path, { method: 'POST', body: body === undefined ? undefined : JSON.stringify(body) })
export const put = <T>(path: string, body: unknown) =>
  api<T>(path, { method: 'PUT', body: JSON.stringify(body) })
export function query(values: Record<string, string | number | undefined | null>) {
  const p = new URLSearchParams()
  Object.entries(values).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') p.set(k, String(v))
  })
  return p.size ? '?' + p : ''
}
export const message = (e: unknown) => (e instanceof Error ? e.message : '请求失败')
export const money = (n: number) =>
  '¥' + Number(n).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
export const date = (d: string) => d?.slice(0, 10) || '—'
export const dateTime = (d: string) => d?.replace('T', ' ').slice(0, 16) || '—'
