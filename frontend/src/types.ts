export type User = {
  id: number
  name: string
  email: string
}

export type AuthResponse = {
  token: string
  user: User
}

export type Habit = {
  id: number
  name: string
  description: string | null
  color: string
  createdDate: string
  archiveDate: string | null
  archived: boolean
  completed: boolean
}

export type DailyCompletion = {
  date: string
  completedCount: number
  totalCount: number
  percentage: number
  future: boolean
  complete: boolean
}

export type MonthStats = {
  year: number
  month: number
  days: DailyCompletion[]
  completedCount: number
  totalCount: number
  completionPercentage: number
}

export type MonthCompletion = {
  month: number
  completedCount: number
  totalCount: number
  percentage: number
  future: boolean
}

export type HeatmapDay = {
  date: string
  completedCount: number
  totalCount: number
  percentage: number
  future: boolean
}

export type YearStats = {
  year: number
  months: MonthCompletion[]
  heatmap: HeatmapDay[]
}

export type Summary = {
  currentStreak: number
  longestStreak: number
  todayPercentage: number
  todayCompleted: number
  todayTotal: number
}
