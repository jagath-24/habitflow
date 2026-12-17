import { useCallback, useEffect, useState } from 'react'
import type { FormEvent, ReactNode } from 'react'
import {
  Archive,
  CalendarDays,
  Check,
  ChevronLeft,
  ChevronRight,
  Flame,
  LoaderCircle,
  LogOut,
  Moon,
  Pencil,
  Plus,
  Sparkles,
  Sun,
  Trophy,
  X,
} from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { api, ApiError, clearToken, getToken, saveToken } from './api'
import type { Habit, MonthStats, Summary, User, YearStats } from './types'

const TIMEZONE = 'Asia/Kolkata'

type Cursor = { year: number; month: number }
type HabitDraft = { name: string; description: string; color: string }

function isoToday() {
  const parts = new Intl.DateTimeFormat('en-CA', {
    timeZone: TIMEZONE,
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
  }).formatToParts(new Date())
  const values = Object.fromEntries(parts.map((part) => [part.type, part.value]))
  return `${values.year}-${values.month}-${values.day}`
}

function localDate(iso: string) {
  return new Date(`${iso}T12:00:00+05:30`)
}

function shiftDate(iso: string, days: number) {
  const date = new Date(`${iso}T12:00:00`)
  date.setDate(date.getDate() + days)
  return date.toISOString().slice(0, 10)
}

function cursorFromDate(iso: string): Cursor {
  return { year: Number(iso.slice(0, 4)), month: Number(iso.slice(5, 7)) }
}

function monthTitle(cursor: Cursor) {
  return new Intl.DateTimeFormat('en-IN', { month: 'long', year: 'numeric', timeZone: TIMEZONE })
    .format(new Date(`${cursor.year}-${String(cursor.month).padStart(2, '0')}-15T12:00:00+05:30`))
}

function friendlyDate(iso: string) {
  return new Intl.DateTimeFormat('en-IN', {
    weekday: 'long',
    day: 'numeric',
    month: 'short',
    timeZone: TIMEZONE,
  }).format(localDate(iso))
}

function shortDate(iso: string) {
  return new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', timeZone: TIMEZONE }).format(localDate(iso))
}

function App() {
  const [token, setToken] = useState(() => getToken())

  useEffect(() => {
    const handleExpired = () => setToken(null)
    window.addEventListener('habitflow:auth-expired', handleExpired)
    return () => window.removeEventListener('habitflow:auth-expired', handleExpired)
  }, [])

  if (!token) {
    return <AuthScreen onAuthenticated={(nextToken) => setToken(nextToken)} />
  }

  return <Dashboard onLogout={() => setToken(null)} />
}

function AuthScreen({ onAuthenticated }: { onAuthenticated: (token: string) => void }) {
  const [mode, setMode] = useState<'login' | 'register'>('login')
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    setError('')
    if (mode === 'register' && password.length < 8) {
      setError('Use at least 8 characters for your password.')
      return
    }
    setBusy(true)
    try {
      const response = mode === 'login'
        ? await api.login({ email, password })
        : await api.register({ name, email, password })
      saveToken(response.token)
      onAuthenticated(response.token)
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Unable to continue.')
    } finally {
      setBusy(false)
    }
  }

  return (
    <main className="auth-page">
      <div className="auth-grid-glow" />
      <section className="auth-card panel">
        <div className="brand-lockup brand-lockup-large">
          <span className="brand-mark" aria-hidden="true"><i /><i /><i /><i /></span>
          <span>habit<span>flow</span></span>
        </div>
        <p className="eyebrow">DAILY RITUALS · ASIA/KOLKATA</p>
        <h1>{mode === 'login' ? 'Make today count.' : 'Start your steady rhythm.'}</h1>
        <p className="auth-subtitle">Small checks. Stronger streaks. A quieter way to keep promises to yourself.</p>
        <form className="auth-form" onSubmit={submit}>
          {mode === 'register' && (
            <label>Display name<input value={name} onChange={(event) => setName(event.target.value)} placeholder="How should we call you?" maxLength={80} required /></label>
          )}
          <label>Email<input type="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder="you@example.com" required /></label>
          <label>Password<input type="password" value={password} onChange={(event) => setPassword(event.target.value)} placeholder="8+ characters" minLength={8} required /></label>
          {error && <div className="form-error">{error}</div>}
          <button className="button button-primary button-large" disabled={busy} type="submit">
            {busy ? <LoaderCircle className="spin" size={17} /> : null}
            {mode === 'login' ? 'Sign in' : 'Create account'}
          </button>
        </form>
        <button className="text-button auth-switch" onClick={() => { setMode(mode === 'login' ? 'register' : 'login'); setError('') }}>
          {mode === 'login' ? 'New here? Create an account' : 'Already have an account? Sign in'}
        </button>
      </section>
    </main>
  )
}

function Dashboard({ onLogout }: { onLogout: () => void }) {
  const today = isoToday()
  const [selectedDate, setSelectedDate] = useState(today)
  const [cursor, setCursor] = useState<Cursor>(cursorFromDate(today))
  const [user, setUser] = useState<User | null>(null)
  const [habits, setHabits] = useState<Habit[]>([])
  const [summary, setSummary] = useState<Summary | null>(null)
  const [monthStats, setMonthStats] = useState<MonthStats | null>(null)
  const [yearStats, setYearStats] = useState<YearStats | null>(null)
  const [busy, setBusy] = useState(true)
  const [actionId, setActionId] = useState<number | null>(null)
  const [error, setError] = useState('')
  const [modal, setModal] = useState<{ mode: 'create' | 'edit'; habit?: Habit } | null>(null)
  const [darkMode, setDarkMode] = useState(() => localStorage.getItem('habitflow.theme') !== 'light')

  useEffect(() => {
    document.documentElement.dataset.theme = darkMode ? 'dark' : 'light'
    localStorage.setItem('habitflow.theme', darkMode ? 'dark' : 'light')
  }, [darkMode])

  const refresh = useCallback(async () => {
    setBusy(true)
    setError('')
    try {
      const [nextUser, nextHabits, nextSummary, nextMonth, nextYear] = await Promise.all([
        api.me(),
        api.habits(selectedDate),
        api.summary(),
        api.month(cursor.year, cursor.month),
        api.year(cursor.year),
      ])
      setUser(nextUser)
      setHabits(nextHabits)
      setSummary(nextSummary)
      setMonthStats(nextMonth)
      setYearStats(nextYear)
    } catch (caught) {
      if (!(caught instanceof ApiError && caught.status === 401)) {
        setError(caught instanceof Error ? caught.message : 'Unable to load your routine.')
      }
    } finally {
      setBusy(false)
    }
  }, [cursor.month, cursor.year, selectedDate])

  useEffect(() => { void refresh() }, [refresh])

  const selectedPercentage = habits.length === 0 ? 0 : Math.round((habits.filter((habit) => habit.completed).length / habits.length) * 100)
  const isPast = selectedDate < today
  const isToday = selectedDate === today

  function chooseDate(nextDate: string) {
    if (!nextDate || nextDate > today) return
    setSelectedDate(nextDate)
    setCursor(cursorFromDate(nextDate))
  }

  function changeMonth(amount: number) {
    const base = new Date(`${cursor.year}-${String(cursor.month).padStart(2, '0')}-15T12:00:00`)
    base.setMonth(base.getMonth() + amount)
    const next = { year: base.getFullYear(), month: base.getMonth() + 1 }
    setCursor(next)
    const candidate = `${next.year}-${String(next.month).padStart(2, '0')}-01`
    if (candidate <= today) setSelectedDate(candidate > today ? today : candidate)
  }

  async function toggleHabit(habit: Habit) {
    if (selectedDate > today || habit.archived) return
    setActionId(habit.id)
    setHabits((current) => current.map((item) => item.id === habit.id ? { ...item, completed: !item.completed } : item))
    try {
      await api.setLog(habit.id, selectedDate, !habit.completed)
      await refresh()
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Unable to update that habit.')
      await refresh()
    } finally {
      setActionId(null)
    }
  }

  async function archiveHabit(habit: Habit) {
    if (!window.confirm(`Archive “${habit.name}”? Past history will stay intact.`)) return
    setActionId(habit.id)
    try {
      await api.archiveHabit(habit.id)
      await refresh()
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Unable to archive that habit.')
    } finally {
      setActionId(null)
    }
  }

  async function saveHabit(draft: HabitDraft) {
    if (modal?.mode === 'edit' && modal.habit) {
      await api.updateHabit(modal.habit.id, draft)
    } else {
      await api.createHabit(draft)
    }
    setModal(null)
    await refresh()
  }

  function logout() {
    clearToken()
    onLogout()
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="brand-lockup">
          <span className="brand-mark" aria-hidden="true"><i /><i /><i /><i /></span>
          <span>habit<span>flow</span></span>
        </div>
        <div className="topbar-actions">
          <span className="timezone-chip"><span className="status-dot" /> IST · Asia/Kolkata</span>
          <button className="icon-button" aria-label="Toggle theme" onClick={() => setDarkMode((value) => !value)}>{darkMode ? <Sun size={17} /> : <Moon size={17} />}</button>
          <button className="icon-button" aria-label="Sign out" onClick={logout}><LogOut size={17} /></button>
        </div>
      </header>

      <main className="dashboard-content">
        <div className="page-heading">
          <div>
            <p className="eyebrow">{friendlyDate(selectedDate)} · {isToday ? 'YOUR FOCUS' : isPast ? 'LOOKING BACK' : 'PLANNING AHEAD'}</p>
            <h1>{user ? `Good to see you, ${user.name.split(' ')[0]}.` : 'Make today count.'}</h1>
            <p className="page-subtitle">{isToday ? 'One honest check at a time.' : `Reviewing your routine for ${shortDate(selectedDate)}.`}</p>
          </div>
          <button className="button button-primary add-habit-button" onClick={() => setModal({ mode: 'create' })}><Plus size={17} /> Add habit</button>
        </div>

        {error && <div className="error-banner"><span>{error}</span><button className="icon-button" onClick={() => setError('')}><X size={16} /></button></div>}

        <section className="stat-grid">
          <StatCard icon={<Flame size={18} />} label="Current streak" value={`${summary?.currentStreak ?? 0}`} suffix="days" accent="teal" />
          <StatCard icon={<Trophy size={18} />} label="Longest streak" value={`${summary?.longestStreak ?? 0}`} suffix="days" accent="amber" />
          <StatCard icon={<Sparkles size={18} />} label={isToday ? "Today's progress" : 'Selected day'} value={`${selectedPercentage}%`} suffix={`${habits.filter((habit) => habit.completed).length}/${habits.length || 0} done`} accent="blue" />
        </section>

        <section className="daily-layout">
          <div className="panel daily-panel">
            <div className="panel-heading">
              <div>
                <p className="eyebrow">DAILY ROUTINE</p>
                <h2>{isToday ? 'Keep the chain alive.' : `${shortDate(selectedDate)} routine`}</h2>
              </div>
              <div className="date-controls">
                <button className="icon-button" aria-label="Previous day" onClick={() => chooseDate(shiftDate(selectedDate, -1))}><ChevronLeft size={17} /></button>
                <input type="date" value={selectedDate} max={today} onChange={(event) => chooseDate(event.target.value)} />
                <button className="icon-button" aria-label="Next day" disabled={selectedDate >= today} onClick={() => chooseDate(shiftDate(selectedDate, 1))}><ChevronRight size={17} /></button>
              </div>
            </div>
            <div className="progress-row">
              <div className="progress-ring" style={{ background: `conic-gradient(var(--teal) ${selectedPercentage * 3.6}deg, var(--track) 0deg)` }}><div><strong>{selectedPercentage}%</strong><span>complete</span></div></div>
              <div className="progress-copy"><strong>{habits.filter((habit) => habit.completed).length} of {habits.length} habits checked</strong><span>{isToday ? 'Your routine is a collection of small promises.' : 'Past dates stay editable so your history stays honest.'}</span></div>
            </div>
            <div className="habit-list">
              {busy && habits.length === 0 ? <LoadingRows /> : habits.length === 0 ? <EmptyState isToday={isToday} onAdd={() => setModal({ mode: 'create' })} /> : habits.map((habit) => (
                <HabitRow key={habit.id} habit={habit} disabled={selectedDate > today || habit.archived || actionId === habit.id} onToggle={() => void toggleHabit(habit)} onEdit={() => setModal({ mode: 'edit', habit })} onArchive={() => void archiveHabit(habit)} />
              ))}
            </div>
          </div>

          <div className="panel month-panel">
            <div className="panel-heading">
              <div><p className="eyebrow">MONTHLY PULSE</p><h2>{monthTitle(cursor)}</h2></div>
              <div className="month-nav"><button className="icon-button" aria-label="Previous month" onClick={() => changeMonth(-1)}><ChevronLeft size={17} /></button><button className="icon-button" aria-label="Next month" disabled={`${cursor.year}-${String(cursor.month).padStart(2, '0')}` >= today.slice(0, 7)} onClick={() => changeMonth(1)}><ChevronRight size={17} /></button></div>
            </div>
            <div className="chart-wrap chart-wrap-month"><ResponsiveContainer width="100%" height={220}><BarChart data={monthStats?.days ?? []} margin={{ top: 8, right: 2, left: -24, bottom: 0 }}><CartesianGrid vertical={false} stroke="var(--grid)" /><XAxis dataKey="date" tickFormatter={(value) => value.slice(8)} tickLine={false} axisLine={false} interval={2} /><YAxis domain={[0, 100]} tickFormatter={(value) => `${value}%`} tickLine={false} axisLine={false} /><Tooltip content={<ChartTooltip />} cursor={{ fill: 'var(--hover)' }} /><Bar dataKey="percentage" name="Completion" fill="var(--teal)" radius={[4, 4, 0, 0]} maxBarSize={16} /></BarChart></ResponsiveContainer></div>
            <div className="chart-footer"><span><i className="legend-dot teal-dot" /> Completed share per day</span><strong>{monthStats?.completionPercentage ?? 0}% <small>month total</small></strong></div>
          </div>
        </section>

        <section className="panel year-panel">
          <div className="panel-heading">
            <div><p className="eyebrow">YEAR IN REVIEW</p><h2>Your consistency, {cursor.year}</h2></div>
            <div className="year-switcher"><button className="icon-button" aria-label="Previous year" onClick={() => setCursor((current) => ({ ...current, year: current.year - 1 }))}><ChevronLeft size={17} /></button><span>{cursor.year}</span><button className="icon-button" aria-label="Next year" disabled={cursor.year >= Number(today.slice(0, 4))} onClick={() => setCursor((current) => ({ ...current, year: current.year + 1 }))}><ChevronRight size={17} /></button></div>
          </div>
          <div className="year-analytics">
            <div className="year-chart"><h3>Monthly completion</h3><ResponsiveContainer width="100%" height={220}><BarChart data={yearStats?.months ?? []} margin={{ top: 8, right: 2, left: -24, bottom: 0 }}><CartesianGrid vertical={false} stroke="var(--grid)" /><XAxis dataKey="month" tickFormatter={(value) => new Date(2026, value - 1, 1).toLocaleString('en-IN', { month: 'short' })} tickLine={false} axisLine={false} /><YAxis domain={[0, 100]} tickFormatter={(value) => `${value}%`} tickLine={false} axisLine={false} /><Tooltip content={<ChartTooltip />} cursor={{ fill: 'var(--hover)' }} /><Bar dataKey="percentage" name="Completion" fill="var(--cyan)" radius={[4, 4, 0, 0]} maxBarSize={24} /></BarChart></ResponsiveContainer></div>
            <div className="heatmap-block"><div className="heatmap-heading"><h3>Daily heatmap</h3><span>Less <i className="heat-cell level-0" /><i className="heat-cell level-1" /><i className="heat-cell level-2" /><i className="heat-cell level-3" /><i className="heat-cell level-4" /> More</span></div><div className="heatmap" aria-label={`${cursor.year} daily completion heatmap`}>{(yearStats?.heatmap ?? []).map((day) => <span key={day.date} className={`heat-cell level-${day.future ? 0 : Math.min(4, Math.ceil(day.percentage / 25))} ${day.future ? 'future-cell' : ''}`} title={`${day.date}: ${day.future ? 'Future' : `${day.percentage}% complete`}`} />)}</div></div>
          </div>
        </section>
        <footer className="app-footer"><span>HABITFLOW</span><span>Built for steady days · {TIMEZONE}</span></footer>
      </main>

      {modal && <HabitModal mode={modal.mode} habit={modal.habit} onClose={() => setModal(null)} onSave={saveHabit} />}
    </div>
  )
}

function StatCard({ icon, label, value, suffix, accent }: { icon: ReactNode; label: string; value: string; suffix: string; accent: string }) {
  return <div className={`panel stat-card accent-${accent}`}><div className="stat-icon">{icon}</div><div className="stat-text"><span>{label}</span><strong>{value}</strong><small>{suffix}</small></div></div>
}

function HabitRow({ habit, disabled, onToggle, onEdit, onArchive }: { habit: Habit; disabled: boolean; onToggle: () => void; onEdit: () => void; onArchive: () => void }) {
  return <div className={`habit-row ${habit.completed ? 'is-complete' : ''} ${habit.archived ? 'is-archived' : ''}`}>
    <button className="habit-check" style={{ borderColor: habit.completed ? habit.color : undefined, background: habit.completed ? habit.color : undefined }} onClick={onToggle} disabled={disabled} aria-label={`${habit.completed ? 'Unmark' : 'Mark'} ${habit.name}`}><Check size={16} /></button>
    <div className="habit-copy"><strong>{habit.name}</strong>{habit.description && <span>{habit.description}</span>}<small><i style={{ background: habit.color }} />{habit.archived ? `Archived ${habit.archiveDate ? shortDate(habit.archiveDate) : ''}` : 'Daily habit'}</small></div>
    {!habit.archived && <div className="habit-actions"><button className="icon-button subtle" aria-label={`Edit ${habit.name}`} onClick={onEdit}><Pencil size={15} /></button><button className="icon-button subtle danger-hover" aria-label={`Archive ${habit.name}`} onClick={onArchive}><Archive size={15} /></button></div>}
  </div>
}

function LoadingRows() {
  return <div className="loading-rows"><span /><span /><span /></div>
}

function EmptyState({ isToday, onAdd }: { isToday: boolean; onAdd: () => void }) {
  return <div className="empty-state"><div className="empty-icon"><CalendarDays size={22} /></div><strong>{isToday ? 'Your routine starts here.' : 'No habits were active that day.'}</strong><span>{isToday ? 'Add one small daily promise and let the history build.' : 'Choose another date or add a new habit for today.'}</span>{isToday && <button className="button button-secondary" onClick={onAdd}><Plus size={16} /> Add your first habit</button>}</div>
}

function ChartTooltip({ active, payload, label }: { active?: boolean; payload?: Array<{ value?: number; name?: string }>; label?: string }) {
  if (!active || !payload?.length) return null
  return <div className="chart-tooltip"><span>{label}</span><strong>{payload[0].value ?? 0}%</strong></div>
}

function HabitModal({ mode, habit, onClose, onSave }: { mode: 'create' | 'edit'; habit?: Habit; onClose: () => void; onSave: (draft: HabitDraft) => Promise<void> }) {
  const [draft, setDraft] = useState<HabitDraft>({ name: habit?.name ?? '', description: habit?.description ?? '', color: habit?.color ?? '#2DD4BF' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  async function submit(event: FormEvent) {
    event.preventDefault()
    if (!draft.name.trim()) { setError('Give this habit a name.'); return }
    setBusy(true)
    try { await onSave(draft) } catch (caught) { setError(caught instanceof Error ? caught.message : 'Unable to save habit.') } finally { setBusy(false) }
  }

  return <div className="modal-backdrop" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}><section className="modal panel" role="dialog" aria-modal="true" aria-labelledby="habit-modal-title"><div className="modal-heading"><div><p className="eyebrow">{mode === 'create' ? 'NEW ROUTINE' : 'EDIT ROUTINE'}</p><h2 id="habit-modal-title">{mode === 'create' ? 'Add a daily habit' : 'Tune this habit'}</h2></div><button className="icon-button" onClick={onClose} aria-label="Close"><X size={17} /></button></div><form className="habit-form" onSubmit={submit}><label>Habit name<input value={draft.name} onChange={(event) => setDraft({ ...draft, name: event.target.value })} maxLength={120} placeholder="Read 10 pages" autoFocus /></label><label>Note <span>optional</span><textarea value={draft.description} onChange={(event) => setDraft({ ...draft, description: event.target.value })} maxLength={280} placeholder="A little context helps future you." rows={3} /></label><label>Accent color<div className="color-picker"><input type="color" value={draft.color} onChange={(event) => setDraft({ ...draft, color: event.target.value })} /><span>{draft.color.toUpperCase()}</span><em style={{ background: draft.color }} /></div></label>{error && <div className="form-error">{error}</div>}<div className="modal-actions"><button type="button" className="button button-secondary" onClick={onClose}>Cancel</button><button type="submit" className="button button-primary" disabled={busy}>{busy ? <LoaderCircle className="spin" size={16} /> : <Check size={16} />}{mode === 'create' ? 'Add habit' : 'Save changes'}</button></div></form></section></div>
}

export { App }
