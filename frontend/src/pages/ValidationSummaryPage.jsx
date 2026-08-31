import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import Card from '../components/Card'
import StatusBadge from '../components/StatusBadge'

const STATUSES = ['PENDING_VALIDATION', 'VALID', 'EXCEPTION', 'CORRECTION_REQUESTED', 'VERIFIED', 'REJECTED']

export default function ValidationSummaryPage() {
  const [status, setStatus] = useState('')
  const [loans, setLoans] = useState({ content: [], totalElements: 0 })
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    setLoading(true)
    const q = status ? `?status=${status}&size=50` : '?size=50'
    api.get(`/loans${q}`).then(setLoans).finally(() => setLoading(false))
  }, [status])

  return (
    <div className="flex flex-col gap-6">
      <h1 className="font-display text-2xl font-semibold text-ink">Validation Summary</h1>

      <div className="flex flex-wrap gap-2">
        <FilterChip label="All" active={status === ''} onClick={() => setStatus('')} />
        {STATUSES.map((s) => (
          <FilterChip key={s} label={s.replace(/_/g, ' ')} active={status === s} onClick={() => setStatus(s)} />
        ))}
      </div>

      <Card title={`Loans (${loans.totalElements ?? 0})`}>
        {loading ? (
          <p className="text-text-muted text-sm">Loading…</p>
        ) : (
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-line text-left text-text-muted">
                <th className="py-2 pr-3 font-medium">Loan ID</th>
                <th className="py-2 pr-3 font-medium">Borrower</th>
                <th className="py-2 pr-3 font-medium">State</th>
                <th className="py-2 pr-3 font-medium">Status</th>
                <th className="py-2 pr-3 font-medium">Updated</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {(loans.content ?? []).map((l) => (
                <tr key={l.id} className="border-b border-line last:border-0">
                  <td className="py-2 pr-3 font-mono-data">{l.loanId}</td>
                  <td className="py-2 pr-3 font-mono-data">{l.borrowerId}</td>
                  <td className="py-2 pr-3">{l.borrowerState}</td>
                  <td className="py-2 pr-3"><StatusBadge value={l.currentStatus} /></td>
                  <td className="py-2 pr-3 text-text-muted">{new Date(l.updatedAt).toLocaleDateString()}</td>
                  <td className="py-2 pr-3 text-right">
                    <Link to={`/loans/${l.loanId}`} className="text-sm text-brass hover:underline">View</Link>
                  </td>
                </tr>
              ))}
              {(loans.content ?? []).length === 0 && (
                <tr><td colSpan={6} className="py-6 text-center text-text-muted">No loans match this filter.</td></tr>
              )}
            </tbody>
          </table>
        )}
      </Card>
    </div>
  )
}

function FilterChip({ label, active, onClick }) {
  return (
    <button
      onClick={onClick}
      className={`rounded-full px-3 py-1 text-xs font-medium ${
        active ? 'bg-ink text-white' : 'bg-white border border-line text-text-muted hover:bg-line/40'
      }`}
    >
      {label}
    </button>
  )
}
