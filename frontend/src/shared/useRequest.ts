import { useCallback, useEffect, useState } from 'react'
import { message } from './api'
export function useRequest<T>(load: () => Promise<T>, deps: unknown[] = []) {
  const [data, setData] = useState<T>(),
    [loading, setLoading] = useState(true),
    [error, setError] = useState(''),
    [revision, setRevision] = useState(0)
  useEffect(() => {
    let alive = true
    setLoading(true)
    setError('')
    load()
      .then((d) => {
        if (alive) setData(d)
      })
      .catch((e) => {
        if (alive) setError(message(e))
      })
      .finally(() => {
        if (alive) setLoading(false)
      })
    return () => {
      alive = false
    }
  }, [...deps, revision])
  const refresh = useCallback(() => setRevision((r) => r + 1), [])
  return { data, loading, error, refresh }
}
