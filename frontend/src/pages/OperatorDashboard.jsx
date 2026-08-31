import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import Card from '../components/Card'
import StatusBadge from '../components/StatusBadge'

export default function OperatorDashboard() {
  const [summary, setSummary] = useState(null)
  const [history, setHistory] = useState([])
  const [error, setError] = useState(null)

  useEffect(() => {
    Promise.all([api.get('/summary'), api.get('/uploads/history')])
      .then(([s, h]) => {
        setSummary(s)
        setHistory(h)
      })
      .catch((e) => setError(e.message))
  }, [])

  return (
    <div className="flex flex-col gap-6">
      <div className="flex items-center justify-between">
        <h1 className="font-display text-2xl font-semibold text-ink">Data Operator Dashboard</h1>
        <Link to="/operator/upload" className="rounded-md bg-ink px-4 py-2 text-sm font-medium text-white hover:bg-ink-soft">
          Upload CSV
        </Link>
      </div>

      {error && <p className="text-critical text-sm">{error}</p>}

      <div className="grid grid-cols-2 gap-4 md:grid-cols-4">
        <StatCard label="Total loans" value={summary?.totalLoans} />
        <StatCard label="Valid" value={summary?.validLoans} tone="pass" />
        <StatCard label="Open exceptions" value={summary?.openExceptions} tone="warning" />
        <StatCard label="Critical exceptions" value={summary?.criticalExceptions} tone="critical" />
      </div>

      <Card title="Import history">
        <table className="w-full text-sm">
          <thead>
            <tr className="border-b border-line text-left text-text-muted">
              <th className="py-2 pr-3 font-medium">File</th>
              <th className="py-2 pr-3 font-medium">Type</th>
              <th className="py-2 pr-3 font-medium">Rows</th>
              <th className="py-2 pr-3 font-medium">Failed</th>
              <th className="py-2 pr-3 font-medium">Status</th>
              <th className="py-2 pr-3 font-medium">Uploaded</th>
            </tr>
          </thead>
          <tbody>
            {history.map((h) => (
              <tr key={h.id} className="border-b border-line last:border-0">
                <td className="py-2 pr-3 font-mono-data">{h.fileName}</td>
                <td className="py-2 pr-3">{h.fileType.replace(/_/g, ' ')}</td>
                <td className="py-2 pr-3">{h.totalRows}</td>
                <td className="py-2 pr-3 text-critical">{h.failedRows}</td>
                <td className="py-2 pr-3"><StatusBadge value={h.status} /></td>
                <td className="py-2 pr-3 text-text-muted">{new Date(h.uploadedAt).toLocaleString()}</td>
              </tr>
            ))}
            {history.length === 0 && (
              <tr><td colSpan={6} className="py-6 text-center text-text-muted">No uploads yet.</td></tr>
            )}
          </tbody>
        </table>
      </Card>
    </div>
  )
}

function StatCard({ label, value, tone }) {
  const toneClass = {
    pass: 'text-pass',
    warning: 'text-warning',
    critical: 'text-critical',
  }[tone] || 'text-ink'
  return (
    <div className="rounded-xl border border-line bg-card p-4 shadow-sm">
      <p className="text-xs uppercase tracking-wide text-text-muted">{label}</p>
      <p className={`mt-1 font-display text-3xl font-semibold ${toneClass}`}>{value ?? '—'}</p>
    </div>
  )
}
