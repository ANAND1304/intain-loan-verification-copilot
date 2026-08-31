import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import Card from '../components/Card'
import StatusBadge from '../components/StatusBadge'

const SEVERITIES = ['CRITICAL', 'WARNING', 'INFO']
const STATUSES = ['OPEN', 'IN_REVIEW', 'APPROVED', 'REJECTED', 'CORRECTION_REQUESTED']

export default function ExceptionQueuePage() {
  const [severity, setSeverity] = useState('')
  const [status, setStatus] = useState('OPEN')
  const [search, setSearch] = useState('')
  const [data, setData] = useState({ content: [], totalElements: 0 })
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    setLoading(true)
    const params = new URLSearchParams({ size: '50' })
    if (severity) params.set('severity', severity)
    if (status) params.set('status', status)
    if (search) params.set('search', search)
    api.get(`/exceptions?${params}`).then(setData).finally(() => setLoading(false))
  }, [severity, status, search])

  return (
    <div className="flex flex-col gap-6">
      <h1 className="font-display text-2xl font-semibold text-ink">Exception Queue</h1>

      <Card>
        <div className="flex flex-wrap items-center gap-3">
          <input
            placeholder="Search loan ID or borrower ID…"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            className="rounded-md border border-line px-3 py-1.5 text-sm outline-none focus:border-brass"
          />
          <select value={status} onChange={(e) => setStatus(e.target.value)} className="rounded-md border border-line px-3 py-1.5 text-sm">
            <option value="">All statuses</option>
            {STATUSES.map((s) => <option key={s} value={s}>{s.replace(/_/g, ' ')}</option>)}
          </select>
          <select value={severity} onChange={(e) => setSeverity(e.target.value)} className="rounded-md border border-line px-3 py-1.5 text-sm">
            <option value="">All severities</option>
            {SEVERITIES.map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
        </div>
      </Card>

      <Card title={`Exceptions (${data.totalElements ?? 0})`}>
        {loading ? (
          <p className="text-sm text-text-muted">Loading…</p>
        ) : (
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-line text-left text-text-muted">
                <th className="py-2 pr-3 font-medium">Loan ID</th>
                <th className="py-2 pr-3 font-medium">Borrower</th>
                <th className="py-2 pr-3 font-medium">Type</th>
                <th className="py-2 pr-3 font-medium">Severity</th>
                <th className="py-2 pr-3 font-medium">Status</th>
                <th className="py-2 pr-3 font-medium">Opened</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {(data.content ?? []).map((e) => (
                <tr key={e.id} className="border-b border-line last:border-0">
                  <td className="py-2 pr-3 font-mono-data">{e.loanId}</td>
                  <td className="py-2 pr-3 font-mono-data">{e.borrowerId}</td>
                  <td className="py-2 pr-3">{e.exceptionType.replace(/_/g, ' ')}</td>
                  <td className="py-2 pr-3"><StatusBadge value={e.severity} /></td>
                  <td className="py-2 pr-3"><StatusBadge value={e.status} /></td>
                  <td className="py-2 pr-3 text-text-muted">{new Date(e.createdAt).toLocaleDateString()}</td>
                  <td className="py-2 pr-3 text-right">
                    <Link to={`/loans/${e.loanId}`} className="text-sm text-brass hover:underline">Open →</Link>
                  </td>
                </tr>
              ))}
              {(data.content ?? []).length === 0 && (
                <tr><td colSpan={7} className="py-6 text-center text-text-muted">No exceptions match this filter.</td></tr>
              )}
            </tbody>
          </table>
        )}
      </Card>
    </div>
  )
}
