import { NavLink, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

const NAV_BY_ROLE = {
  DATA_OPERATOR: [
    { to: '/operator', label: 'Dashboard' },
    { to: '/operator/upload', label: 'Upload CSV' },
    { to: '/operator/validation-summary', label: 'Validation Summary' },
  ],
  REVIEWER: [
    { to: '/reviewer', label: 'Dashboard' },
    { to: '/reviewer/exceptions', label: 'Exception Queue' },
  ],
  DATA_CONSUMER: [
    { to: '/consumer', label: 'Dashboard' },
    { to: '/consumer/verified-records', label: 'Verified Records' },
    { to: '/consumer/audit-trail', label: 'Audit Trail' },
  ],
}

export default function Layout({ children }) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const links = user ? NAV_BY_ROLE[user.role] || [] : []

  return (
    <div className="min-h-screen bg-paper">
      <header className="border-b border-line bg-ink text-white">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-6 py-3.5">
          <div className="flex items-center gap-8">
            <div className="flex items-center gap-2.5">
              <div className="flex h-8 w-8 items-center justify-center rounded-md border border-brass text-brass">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5">
                  <path d="M20 6 9 17l-5-5" />
                </svg>
              </div>
              <div>
                <p className="font-display text-sm font-semibold leading-none">Loan Data Verification Copilot</p>
                <p className="text-[11px] text-white/50 leading-none mt-1">Intain Campus FinTech Challenge 2026</p>
              </div>
            </div>
            <nav className="flex items-center gap-1">
              {links.map((l) => (
                <NavLink
                  key={l.to}
                  to={l.to}
                  end={l.to.split('/').length === 2}
                  className={({ isActive }) =>
                    `rounded-md px-3 py-1.5 text-sm font-medium transition-colors ${
                      isActive ? 'bg-white/10 text-white' : 'text-white/70 hover:text-white hover:bg-white/5'
                    }`
                  }
                >
                  {l.label}
                </NavLink>
              ))}
            </nav>
          </div>
          {user && (
            <div className="flex items-center gap-3">
              <div className="text-right">
                <p className="text-sm font-medium leading-none">{user.fullName}</p>
                <p className="text-[11px] text-white/50 leading-none mt-1 font-mono-data">{user.role}</p>
              </div>
              <button
                onClick={() => {
                  logout()
                  navigate('/login')
                }}
                className="rounded-md border border-white/20 px-3 py-1.5 text-sm text-white/80 hover:bg-white/10"
              >
                Sign out
              </button>
            </div>
          )}
        </div>
      </header>
      <main className="mx-auto max-w-7xl px-6 py-8">{children}</main>
    </div>
  )
}
