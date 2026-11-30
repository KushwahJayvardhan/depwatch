import React, { createContext, useContext, useState } from 'react'
import { api, setToken } from '../api/client'

interface AuthState {
  loggedIn: boolean
  login: (email: string, password: string) => Promise<void>
  register: (email: string, password: string) => Promise<void>
  logout: () => void
}

const AuthContext = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [loggedIn, setLoggedIn] = useState(false)

  const login = async (email: string, password: string) => {
    const { data } = await api.post<{ token: string }>('/api/auth/login', { email, password })
    setToken(data.token)
    setLoggedIn(true)
  }

  const register = async (email: string, password: string) => {
    const { data } = await api.post<{ token: string }>('/api/auth/register', { email, password })
    setToken(data.token)
    setLoggedIn(true)
  }

  const logout = () => {
    setToken(null)
    setLoggedIn(false)
  }

  return (
    <AuthContext.Provider value={{ loggedIn, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider')
  return ctx
}
