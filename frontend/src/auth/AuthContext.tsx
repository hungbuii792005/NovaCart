import { createContext, useCallback, useContext, useEffect, useRef, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { authApi, type AuthResult } from '../api/services'
import { setAuthToken } from '../api/client'
import type { User } from '../types'

type Auth = {
  user: User | null
  login: (email: string, password: string) => Promise<void>
  register: (email: string, password: string, displayName: string) => Promise<void>
  logout: () => void
}

const Context = createContext<Auth | null>(null)
const privateQueries = new Set(['addresses', 'cart', 'orders', 'order'])

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<User | null>(null)
  const expiryTimer = useRef<number | undefined>(undefined)
  const queryClient = useQueryClient()
  const clearPrivateQueries = useCallback(() => {
    queryClient.removeQueries({
      predicate: ({ queryKey: [key] }) =>
        typeof key === 'string' && (privateQueries.has(key) || key.startsWith('admin-')),
    })
  }, [queryClient])

  const logout = useCallback(() => {
    window.clearTimeout(expiryTimer.current)
    setAuthToken(null)
    clearPrivateQueries()
    setUser(null)
  }, [clearPrivateQueries])

  useEffect(() => {
    window.addEventListener('auth:expired', logout)
    return () => {
      window.removeEventListener('auth:expired', logout)
      window.clearTimeout(expiryTimer.current)
    }
  }, [logout])

  const save = (result: AuthResult) => {
    window.clearTimeout(expiryTimer.current)
    clearPrivateQueries()
    setAuthToken(result.accessToken)
    setUser(result.user)
    expiryTimer.current = window.setTimeout(logout, result.expiresIn * 1000)
  }

  const login = async (email: string, password: string) => save(await authApi.login({ email, password }))
  const register = async (email: string, password: string, displayName: string) =>
    save(await authApi.register({ email, password, displayName }))

  return <Context.Provider value={{ user, login, register, logout }}>{children}</Context.Provider>
}

export function useAuth() {
  const value = useContext(Context)
  if (!value) throw new Error('AuthProvider is required')
  return value
}
