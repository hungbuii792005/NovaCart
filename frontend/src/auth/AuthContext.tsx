import { createContext, useContext, useEffect, useState } from 'react'
import { authApi } from '../api/services'
import { setAuthToken } from '../api/client'
import type { User } from '../types'
type Auth = { user: User | null; login: (email: string, password: string) => Promise<void>; register: (email: string, password: string, displayName: string) => Promise<void>; logout: () => void }
const Context = createContext<Auth | null>(null)
export function AuthProvider({ children }: { children: React.ReactNode }) { const [user, setUser] = useState<User | null>(null)
  useEffect(() => { const expire = () => { setAuthToken(null); setUser(null) }; window.addEventListener('auth:expired', expire); return () => window.removeEventListener('auth:expired', expire) }, [])
  const save = (result: any) => { setAuthToken(result.accessToken); setUser(result.user) }
  const login = async (email: string, password: string) => save(await authApi.login({ email, password }))
  const register = async (email: string, password: string, displayName: string) => save(await authApi.register({ email, password, displayName }))
  return <Context.Provider value={{ user, login, register, logout: () => { setAuthToken(null); setUser(null) } }}>{children}</Context.Provider> }
export const useAuth = () => { const value = useContext(Context); if (!value) throw new Error('AuthProvider is required'); return value }
