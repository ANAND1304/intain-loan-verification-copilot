import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { api } from '../api/client'
import Card from '../components/Card'

export default function AuditTrailPage() {
  const [searchParams, setSearchParams] = useSearchParams()
  const [loanId, setLoanId] = useState(searchParams.get('loanId') || '')
  const [entries, setEntries] = useState([])
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    setLoading(true)
    const req = loanId ? api.get(`/audit/${loanId}`) : api.get('/audit/recent/all')
    req.then(setEntries).catch(() => setEntries([])).finally(() => setLoading(false))
  }, [loanId])

  return (
    <div className="flex flex-col gap-6">
      <div className="flex items-center justify-between">
        <h1 className="font-display text-2xl font-semibold text-ink">Audit Trail</h1>
        <form
          onSubmit={(e) => { e.preventDefault(); setSearchParams(loanId ? { loanId } : {}) }}
          className="flex gap-2"
        >
          <input
            value={loanId}
            onChange={(e) => setLoanId(e.target.value)}
            placeholder="Filter by loan ID…"
            className="rounded-md border border-line px-3 py-1.5 text-sm outline-none focus:border-brass"
          />
          <button type="submit" className="rounded-md border border-line px-3 py-1.5 text-sm hover:bg-line/40">Filter</button>
        </form>
      </div>

      <Card title={loanId ? `Events for ${loanId}` : 'Recent events (all loans)'}>
        {loading ? (
          <p className="text-sm text-text-muted">Loading…</p>
        ) : (
          <div className="flex flex-col">
            {entries.map((e) => (
              <div key={e.id} className="flex items-start gap-4 border-b border-line py-2.5 last:border-0 text-sm">
                <span className="w-44 shrink-0 font-mono-data text-xs text-text-muted">{new Date(e.createdAt).toLocaleString()}</span>
                <span className="w-56 shrink-0 font-mono-data text-xs font-semibold text-ink">{e.eventType}</span>
                <span className="flex-1 text-ink">{e.description}</span>
                {e.loanId && <span className="font-mono-data text-xs text-text-muted">{e.loanId}</span>}
              </div>
            ))}
            {entries.length === 0 && <p className="py-6 text-center text-text-muted">No audit events found.</p>}
          </div>
        )}
      </Card>
    </div>
  )
}
