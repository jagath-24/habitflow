import type { AuthResponse, Habit, MonthStats, Summary, User, YearStats } from './types'

const TOKEN_KEY = 'habitflow.token'
const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '/api'

export class ApiError extends Error {
  status: number
  constructor(message: string, status: number) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

export function getToken() {
  return localStorage.getItem(TOKEN_KEY)
}

export function saveToken(token: string) {
  localStorage.setItem(TOKEN_KEY, token)
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY)
}

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Content-Type', 'application/json')
  const token = getToken()
  if (token) headers.set('Authorization', `Bearer ${token}`)

  const response = await fetch(`${API_BASE}${path}`, { ...init, headers })
  const raw = await response.text()
  const body = raw ? JSON.parse(raw) : null
  if (!response.ok) {
    if (response.status === 401) {
      clearToken()
      window.dispatchEvent(new Event('habitflow:auth-expired'))
    }
    const message = body?.message ?? 'Something went wrong. Try again.'
    throw new ApiError(message, response.status)
  }
  return body as T
}

export const api = {
  register: (payload: { name: string; email: string; password: string }) =>
    request<AuthResponse>('/auth/register', { method: 'POST', body: JSON.stringify(payload) }),
  login: (payload: { email: string; password: string }) =>
    request<AuthResponse>('/auth/login', { method: 'POST', body: JSON.stringify(payload) }),
  me: () => request<User>('/auth/me'),
  habits: (date: string) => request<Habit[]>(`/habits?date=${date}`),
  createHabit: (payload: { name: string; description: string; color: string }) =>
    request<Habit>('/habits', { method: 'POST', body: JSON.stringify(payload) }),
  updateHabit: (id: number, payload: { name: string; description: string; color: string }) =>
    request<Habit>(`/habits/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  archiveHabit: (id: number) => request<Habit>(`/habits/${id}/archive`, { method: 'PATCH' }),
  setLog: (id: number, date: string, completed: boolean) =>
    request<Habit>(`/habits/${id}/logs/${date}`, { method: 'PUT', body: JSON.stringify({ completed }) }),
  month: (year: number, month: number) => request<MonthStats>(`/stats/month?year=${year}&month=${month}`),
  year: (year: number) => request<YearStats>(`/stats/year?year=${year}`),
  summary: () => request<Summary>('/stats/summary'),
}
