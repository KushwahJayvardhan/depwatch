import axios from 'axios'

/**
 * JWT is kept in module memory rather than localStorage.
 * This means an XSS bug cannot trivially steal the token.
 * Trade-off: a page refresh logs the user out.
 * Upgrade path: short-lived access token + httpOnly refresh cookie (see README).
 */
let token: string | null = null

export const setToken = (t: string | null): void => {
  token = t
}

export const getToken = (): string | null => token

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? '',
})

api.interceptors.request.use((config) => {
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// Types

export type Ecosystem = 'NPM' | 'MAVEN' | 'PYPI'
export type FreshnessStatus =
  | 'UP_TO_DATE'
  | 'PATCH_BEHIND'
  | 'MINOR_BEHIND'
  | 'MAJOR_BEHIND'
  | 'UNKNOWN'

export interface ProjectSummary {
  id: number
  name: string
  ecosystem: Ecosystem
  lastScannedAt: string | null
  total: number
  outdated: number
  majorBehind: number
  vulnerable: number
}

export interface Dependency {
  id: number
  name: string
  currentVersion: string | null
  latestVersion: string | null
  status: FreshnessStatus
  vulnerable: boolean
  vulnIds: string[]
}
