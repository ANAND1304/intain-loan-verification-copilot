import { useState } from 'react'
import { api } from '../api/client'
import Card from '../components/Card'

const FILE_TYPES = [
  { key: 'loan-tape', label: 'Loan Tape (primary)', hint: 'loan_tape.csv - creates/updates canonical loan records' },
  { key: 'servicer-update', label: 'Servicer Update', hint: 'servicer_update.csv - second source, compared for conflicts' },
  { key: 'document-manifest', label: 'Document Manifest', hint: 'document_manifest.csv - loan_id → document_status' },
]

export default function UploadCsvPage() {
  const [activeType, setActiveType] = useState('loan-tape')
  const [file, setFile] = useState(null)
  const [uploading, setUploading] = useState(false)
  const [result, setResult] = useState(null)
  const [error, setError] = useState(null)

  async function handleUpload(e) {
    e.preventDefault()
    if (!file) return
    setUploading(true)
    setError(null)
    setResult(null)
    try {
      const formData = new FormData()
      formData.append('file', file)
      const res = await api.postForm(`/uploads/${activeType}`, formData)
      setResult(res)
    } catch (err) {
      setError(err.message)
    } finally {
      setUploading(false)
    }
  }

  return (
    <div className="flex flex-col gap-6">
      <h1 className="font-display text-2xl font-semibold text-ink">Upload CSV</h1>

      <Card>
        <div className="mb-5 flex gap-2">
          {FILE_TYPES.map((t) => (
            <button
              key={t.key}
              onClick={() => { setActiveType(t.key); setResult(null); setError(null) }}
              className={`rounded-md px-3 py-1.5 text-sm font-medium ${
                activeType === t.key ? 'bg-ink text-white' : 'bg-line/50 text-text-muted hover:bg-line'
              }`}
            >
              {t.label}
            </button>
          ))}
        </div>
        <p className="mb-4 text-sm text-text-muted">{FILE_TYPES.find((t) => t.key === activeType)?.hint}</p>

        <form onSubmit={handleUpload} className="flex items-end gap-3">
          <div className="flex-1">
            <input
              type="file"
              accept=".csv"
              onChange={(e) => setFile(e.target.files?.[0] ?? null)}
              className="block w-full rounded-md border border-line bg-paper px-3 py-2 text-sm file:mr-3 file:rounded file:border-0 file:bg-ink file:px-3 file:py-1.5 file:text-white"
            />
          </div>
          <button
            type="submit"
            disabled={!file || uploading}
            className="rounded-md bg-brass px-4 py-2 text-sm font-medium text-ink hover:bg-brass/90 disabled:opacity-50"
          >
            {uploading ? 'Uploading…' : 'Upload & validate'}
          </button>
        </form>

        {error && <p className="mt-4 text-sm text-critical">{error}</p>}
      </Card>

      {result && (
        <Card title="Upload summary">
          <div className="grid grid-cols-3 gap-4 mb-5">
            <Metric label="Total rows" value={result.totalRows} />
            <Metric label="Imported" value={result.successfulRows} tone="pass" />
            <Metric label="Failed" value={result.failedRows} tone="critical" />
          </div>

          {result.failedRowSamples?.length > 0 && (
            <>
              <h4 className="mb-2 text-sm font-semibold text-ink">Failed rows (sample)</h4>
              <div className="max-h-80 overflow-auto rounded-md border border-line">
                <table className="w-full text-xs">
                  <thead className="bg-paper">
                    <tr className="text-left text-text-muted">
                      <th className="px-3 py-2 font-medium">Row</th>
                      <th className="px-3 py-2 font-medium">Loan ID</th>
                      <th className="px-3 py-2 font-medium">Reason</th>
                    </tr>
                  </thead>
                  <tbody>
                    {result.failedRowSamples.map((r, i) => (
                      <tr key={i} className="border-t border-line">
                        <td className="px-3 py-2 font-mono-data">{r.rowNumber}</td>
                        <td className="px-3 py-2 font-mono-data">{r.loanId || '—'}</td>
                        <td className="px-3 py-2 text-critical">{r.reason}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          )}
        </Card>
      )}
    </div>
  )
}

function Metric({ label, value, tone }) {
  const toneClass = { pass: 'text-pass', critical: 'text-critical' }[tone] || 'text-ink'
  return (
    <div>
      <p className="text-xs uppercase tracking-wide text-text-muted">{label}</p>
      <p className={`font-display text-2xl font-semibold ${toneClass}`}>{value}</p>
    </div>
  )
}
