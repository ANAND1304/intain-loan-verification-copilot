import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

const ROLE_HOME = {
  DATA_OPERATOR: '/operator',
  REVIEWER: '/reviewer',
  DATA_CONSUMER: '/consumer',
}

const DEMO_ACCOUNTS = [
  { email: 'operator@example.com', label: 'Data Operator' },
  { email: 'reviewer@example.com', label: 'Reviewer' },
  { email: 'consumer@example.com', label: 'Data Consumer' },
]

export default function LoginPage() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  const [submitting, setSubmitting] = useState(false)
  const { login } = useAuth()
  const navigate = useNavigate()

  async function handleSubmit(e) {
    e.preventDefault()
    setError(null)
    setSubmitting(true)
    try {
      const user = await login(email, password)
      navigate(ROLE_HOME[user.role] || '/login')
    } catch (err) {
      setError(err.message || 'Login failed')
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-ink px-4">
      <div className="w-full max-w-md">
        <div className="mb-8 text-center">
          <div className="mx-auto mb-4 flex h-12 w-12 items-center justify-center rounded-full border-2 border-brass text-brass">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5">
              <path d="M20 6 9 17l-5-5" />
            </svg>
          </div>
          <h1 className="font-display text-2xl font-semibold text-white">Loan Data Verification Copilot</h1>
          <p className="mt-1 text-sm text-white/50">Intain Campus FinTech Challenge 2026 · Full Stack Track</p>
        </div>

        <form onSubmit={handleSubmit} className="rounded-xl border border-white/10 bg-ink-soft p-6 shadow-xl">
          <label className="block text-sm font-medium text-white/80">Email</label>
          <input
            type="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            placeholder="you@example.com"
            className="mt-1 mb-4 w-full rounded-md border border-white/15 bg-ink px-3 py-2 text-white placeholder-white/30 outline-none focus:border-brass"
          />
          <label className="block text-sm font-medium text-white/80">Password</label>
          <input
            type="password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            placeholder="••••••••"
            className="mt-1 mb-4 w-full rounded-md border border-white/15 bg-ink px-3 py-2 text-white placeholder-white/30 outline-none focus:border-brass"
          />
          {error && <p className="mb-4 text-sm text-critical">{error}</p>}
          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-md bg-brass py-2.5 font-medium text-ink hover:bg-brass/90 disabled:opacity-60"
          >
            {submitting ? 'Signing in…' : 'Sign in'}
          </button>
        </form>

        <div className="mt-6 rounded-lg border border-white/10 bg-white/5 p-4">
          <p className="mb-2 text-xs font-medium uppercase tracking-wider text-white/50">Demo accounts (password: Password123!)</p>
          <div className="flex flex-col gap-1.5">
            {DEMO_ACCOUNTS.map((a) => (
              <button
                key={a.email}
                type="button"
                onClick={() => {
                  setEmail(a.email)
                  setPassword('Password123!')
                }}
                className="flex items-center justify-between rounded-md px-2 py-1.5 text-left text-sm text-white/80 hover:bg-white/10"
              >
                <span>{a.label}</span>
                <span className="font-mono-data text-xs text-white/40">{a.email}</span>
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  )
}
