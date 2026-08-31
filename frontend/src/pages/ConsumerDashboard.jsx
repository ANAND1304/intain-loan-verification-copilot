import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import Card from '../components/Card'

export default function ConsumerDashboard() {
  const [summary, setSummary] = useState(null)

  useEffect(() => {
    api.get('/summary').then(setSummary)
  }, [])

  return (
    <div className="flex flex-col gap-6">
      <h1 className="font-display text-2xl font-semibold text-ink">Data Consumer Dashboard</h1>

      <div className="grid grid-cols-2 gap-4 md:grid-cols-4">
        <Stat label="Verified records" value={summary?.verifiedLoans} tone="pass" />
        <Stat label="Total loans" value={summary?.totalLoans} />
        <Stat label="Data quality score" value={summary ? `${summary.dataQualityScorePercent}%` : '—'} tone="pass" />
        <Stat label="Open exceptions" value={summary?.openExceptions} tone="warning" />
      </div>

      <div className="grid grid-cols-2 gap-6">
        <Card title="Verified records">
          <p className="mb-3 text-sm text-text-muted">Browse the canonical, hashed, and traceable loan dataset.</p>
          <Link to="/consumer/verified-records" className="text-sm text-brass hover:underline">Open verified records →</Link>
        </Card>
        <Card title="Audit trail">
          <p className="mb-3 text-sm text-text-muted">Inspect the full lineage of any loan, from upload to verification.</p>
          <Link to="/consumer/audit-trail" className="text-sm text-brass hover:underline">Open audit trail →</Link>
        </Card>
      </div>
    </div>
  )
}

function Stat({ label, value, tone }) {
  const toneClass = { pass: 'text-pass', warning: 'text-warning' }[tone] || 'text-ink'
  return (
    <div className="rounded-xl border border-line bg-card p-4 shadow-sm">
      <p className="text-xs uppercase tracking-wide text-text-muted">{label}</p>
      <p className={`mt-1 font-display text-3xl font-semibold ${toneClass}`}>{value ?? '—'}</p>
    </div>
  )
}
