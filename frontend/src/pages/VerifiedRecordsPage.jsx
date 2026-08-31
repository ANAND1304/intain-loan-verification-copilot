import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { api } from '../api/client'
import Card from '../components/Card'
import VerificationSeal from '../components/VerificationSeal'

export default function VerifiedRecordsPage() {
  const [search, setSearch] = useState('')
  const [data, setData] = useState({ content: [], totalElements: 0 })

  useEffect(() => {
    const params = new URLSearchParams({ size: '30' })
    if (search) params.set('search', search)
    api.get(`/verified-loans?${params}`).then(setData)
  }, [search])

  async function exportRecord(loanId) {
    await api.post(`/verified-loans/${loanId}/export`, {})
    alert(`Verified record for ${loanId} marked as exported (audit trail updated).`)
  }

  return (
    <div className="flex flex-col gap-6">
      <div className="flex items-center justify-between">
        <h1 className="font-display text-2xl font-semibold text-ink">Verified Records</h1>
        <input
          placeholder="Search loan ID…"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          className="rounded-md border border-line px-3 py-1.5 text-sm outline-none focus:border-brass"
        />
      </div>

      <div className="grid grid-cols-2 gap-4">
        {(data.content ?? []).map((v) => (
          <Card key={v.id}>
            <div className="flex items-start justify-between mb-3">
              <Link to={`/loans/${v.loanId}`} className="font-mono-data font-semibold text-ink hover:text-brass">{v.loanId}</Link>
              <button onClick={() => exportRecord(v.loanId)} className="text-xs text-brass hover:underline">Export</button>
            </div>
            <VerificationSeal hash={v.recordHash} verifiedAt={v.verifiedAt} />
            <p className="mt-3 text-xs text-text-muted">Verified by {v.verifiedByEmail}</p>
            {v.sourceFileName && <p className="text-xs text-text-muted">Source: {v.sourceFileName}</p>}
            {v.exportedAt && <p className="text-xs text-pass">Exported {new Date(v.exportedAt).toLocaleString()}</p>}
          </Card>
        ))}
        {(data.content ?? []).length === 0 && (
          <p className="col-span-2 py-6 text-center text-text-muted">No verified records yet.</p>
        )}
      </div>
    </div>
  )
}
