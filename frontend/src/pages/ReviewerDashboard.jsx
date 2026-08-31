import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import Card from '../components/Card'
import StatusBadge from '../components/StatusBadge'

export default function ReviewerDashboard() {
  const [summary, setSummary] = useState(null)
  const [pending, setPending] = useState({ content: [] })
  const [recent, setRecent] = useState({ content: [] })

  useEffect(() => {
    api.get('/summary').then(setSummary)
    api.get('/exceptions?status=OPEN&size=10').then(setPending)
    api.get('/exceptions?status=APPROVED&size=5').then(setRecent)
  }, [])

  return (
    <div className="flex flex-col gap-6">
      <h1 className="font-display text-2xl font-semibold text-ink">Reviewer Dashboard</h1>

      <div className="grid grid-cols-2 gap-4 md:grid-cols-4">
        <Stat label="Open exceptions" value={summary?.openExceptions} tone="warning" />
        <Stat label="Critical" value={summary?.criticalExceptions} tone="critical" />
        <Stat label="Verified" value={summary?.verifiedLoans} tone="pass" />
        <Stat label="Data quality" value={summary ? `${summary.dataQualityScorePercent}%` : '—'} />
      </div>

      <Card title="Pending decisions" action={<Link to="/reviewer/exceptions" className="text-sm text-brass hover:underline">Open exception queue →</Link>}>
        <ExceptionList items={pending.content} />
      </Card>

      <Card title="Recent decisions">
        <ExceptionList items={recent.content} />
      </Card>
    </div>
  )
}

function ExceptionList({ items = [] }) {
  if (items.length === 0) return <p className="text-sm text-text-muted">Nothing here yet.</p>
  return (
    <table className="w-full text-sm">
      <thead>
        <tr className="border-b border-line text-left text-text-muted">
          <th className="py-2 pr-3 font-medium">Loan ID</th>
          <th className="py-2 pr-3 font-medium">Type</th>
          <th className="py-2 pr-3 font-medium">Severity</th>
          <th className="py-2 pr-3 font-medium">Status</th>
          <th></th>
        </tr>
      </thead>
      <tbody>
        {items.map((e) => (
          <tr key={e.id} className="border-b border-line last:border-0">
            <td className="py-2 pr-3 font-mono-data">{e.loanId}</td>
            <td className="py-2 pr-3">{e.exceptionType.replace(/_/g, ' ')}</td>
            <td className="py-2 pr-3"><StatusBadge value={e.severity} /></td>
            <td className="py-2 pr-3"><StatusBadge value={e.status} /></td>
            <td className="py-2 pr-3 text-right">
              <Link to={`/loans/${e.loanId}`} className="text-sm text-brass hover:underline">Review →</Link>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  )
}

function Stat({ label, value, tone }) {
  const toneClass = { pass: 'text-pass', warning: 'text-warning', critical: 'text-critical' }[tone] || 'text-ink'
  return (
    <div className="rounded-xl border border-line bg-card p-4 shadow-sm">
      <p className="text-xs uppercase tracking-wide text-text-muted">{label}</p>
      <p className={`mt-1 font-display text-3xl font-semibold ${toneClass}`}>{value ?? '—'}</p>
    </div>
  )
}
