import { createContext, useContext, useEffect, useState, type ReactNode } from 'react'
import { api, post } from '../../../shared/api'
import type { Profile } from '../../../shared/types'
const AuthContext = createContext<{
  user: Profile | null
  loading: boolean
  login: (username: string, password: string) => Promise<void>
  logout: () => Promise<void>
  refresh: () => Promise<void>
}>({
  user: null,
  loading: true,
  login: async () => {},
  logout: async () => {},
  refresh: async () => {},
})
export const useAuth = () => useContext(AuthContext)
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<Profile | null>(null),
    [loading, setLoading] = useState(true)
  useEffect(() => {
    let alive = true
    api<Profile>('/auth/me')
      .then((u) => {
        if (alive) setUser(u)
      })
      .catch(() => {})
      .finally(() => {
        if (alive) setLoading(false)
      })
    const unauth = () => setUser(null)
    window.addEventListener('xuetu-unauthorized', unauth)
    return () => {
      alive = false
      window.removeEventListener('xuetu-unauthorized', unauth)
    }
  }, [])
  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        login: async (username, password) =>
          setUser(await post<Profile>('/auth/login', { username, password })),
        refresh: async () => setUser(await api<Profile>('/auth/me')),
        logout: async () => {
          try {
            await post('/auth/logout')
          } finally {
            setUser(null)
          }
        },
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}
