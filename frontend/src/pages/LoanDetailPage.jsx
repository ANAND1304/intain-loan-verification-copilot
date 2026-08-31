import { useEffect, useState, useCallback } from 'react'
import { useParams, Link } from 'react-router-dom'
import { api } from '../api/client'
import { useAuth } from '../context/AuthContext'
import Card from '../components/Card'
import StatusBadge from '../components/StatusBadge'
import VerificationSeal from '../components/VerificationSeal'

const AI_ACTIONS = [
  { key: 'explain', label: 'Explain failure' },
  { key: 'suggest-correction', label: 'Suggest correction' },
  { key: 'compare-conflict', label: 'Compare conflict' },
  { key: 'reviewer-notes', label: 'Generate reviewer notes' },
  { key: 'classify-severity', label: 'Classify severity' },
]

export default function LoanDetailPage() {
  const { loanId } = useParams()
  const { user } = useAuth()
  const [detail, setDetail] = useState(null)
  const [verified, setVerified] = useState(null)
  const [error, setError] = useState(null)
  const [aiBusy, setAiBusy] = useState(null)
  const [comment, setComment] = useState('')
  const [editField, setEditField] = useState('')
  const [editValue, setEditValue] = useState('')

  const load = useCallback(() => {
    api.get(`/loans/${loanId}`).then(setDetail).catch((e) => setError(e.message))
    api.get(`/verified-loans/${loanId}`).then(setVerified).catch(() => setVerified(null))
  }, [loanId])

  useEffect(() => { load() }, [load])

  if (error) return <p className="text-critical">{error}</p>
  if (!detail) return <p className="text-text-muted">Loading…</p>

  const { loan, validationResults, reviewHistory, aiRecommendations, openExceptionId } = detail
  const isReviewer = user?.role === 'REVIEWER'
  const failures = validationResults.filter((r) => !r.passed)

  async function runAi(actionKey) {
    setAiBusy(actionKey)
    try {
      const q = openExceptionId ? `?exceptionId=${openExceptionId}` : ''
      await api.post(`/ai/loans/${loanId}/${actionKey}${q}`, {})
      load()
    } catch (e) {
      alert(e.message)
    } finally {
      setAiBusy(null)
    }
  }

  async function decide(recId, decision) {
    try {
      await api.post(`/ai/recommendations/${recId}/decision`, { decision })
      load()
    } catch (e) {
      alert(e.message)
    }
  }

  async function submitComment(e) {
    e.preventDefault()
    if (!comment.trim() || !openExceptionId) return
    await api.post(`/exceptions/${openExceptionId}/comments`, { commentText: comment })
    setComment('')
    load()
  }

  async function submitFieldEdit(e) {
    e.preventDefault()
    if (!editField || !openExceptionId) return
    await api.put(`/exceptions/${openExceptionId}/fields`, { fieldName: editField, newValue: editValue })
    setEditField('')
    setEditValue('')
    load()
  }

  async function decision(action) {
    if (!openExceptionId) return
    await api.post(`/exceptions/${openExceptionId}/${action}`, { comment: comment || null })
    setComment('')
    load()
  }

  return (
    <div className="flex flex-col gap-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="font-display text-2xl font-semibold text-ink font-mono-data">{loan.loanId}</h1>
          <p className="text-sm text-text-muted">Borrower {loan.borrowerId}</p>
        </div>
        <div className="flex items-center gap-2">
          <StatusBadge value={loan.currentStatus} />
          <Link to={`/consumer/audit-trail?loanId=${loanId}`} className="text-sm text-brass hover:underline">View audit trail →</Link>
        </div>
      </div>

      {verified && <VerificationSeal hash={verified.recordHash} verifiedAt={verified.verifiedAt} />}

      <div className="grid grid-cols-3 gap-6">
        <Card title="Loan fields" className="col-span-2">
          <dl className="grid grid-cols-2 gap-x-6 gap-y-3 text-sm">
            {[
              ['Loan type', loan.loanType], ['Origination', loan.originationDate], ['Maturity', loan.maturityDate],
              ['Original principal', loan.originalPrincipal], ['Current balance', loan.currentBalance],
              ['Interest rate', loan.interestRate ? `${loan.interestRate}%` : null], ['Term (months)', loan.termMonths],
              ['Borrower state', loan.borrowerState], ['Loan purpose', loan.loanPurpose], ['Credit grade', loan.creditGrade],
              ['Payment status', loan.paymentStatus], ['Days past due', loan.daysPastDue],
              ['Servicer', loan.servicerName], ['Document status', loan.documentStatus],
              ['Source system', loan.sourceSystem], ['Last updated', loan.lastUpdatedAt],
            ].map(([label, value]) => (
              <div key={label}>
                <dt className="text-xs uppercase tracking-wide text-text-muted">{label}</dt>
                <dd className="font-mono-data text-ink">{value ?? '—'}</dd>
              </div>
            ))}
          </dl>
        </Card>

        <Card title={`Validation (${failures.length} failing)`}>
          <div className="flex flex-col gap-2 max-h-96 overflow-auto">
            {validationResults.map((r) => (
              <div key={r.id} className={`rounded-md border p-2.5 text-xs ${r.passed ? 'border-line' : 'border-critical/30 bg-critical-soft/40'}`}>
                <div className="flex items-center justify-between">
                  <span className="font-mono-data font-medium">{r.ruleCode}</span>
                  <StatusBadge value={r.passed ? 'PASS' : r.severity} />
                </div>
                <p className="mt-1 text-text-muted">{r.message}</p>
              </div>
            ))}
          </div>
        </Card>
      </div>

      {isReviewer && (
        <Card title="AI Review Panel">
          <div className="flex flex-wrap gap-2 mb-4">
            {AI_ACTIONS.map((a) => (
              <button
                key={a.key}
                onClick={() => runAi(a.key)}
                disabled={aiBusy === a.key}
                className="rounded-md border border-line bg-paper px-3 py-1.5 text-xs font-medium text-ink hover:bg-line/40 disabled:opacity-50"
              >
                {aiBusy === a.key ? 'Running…' : a.label}
              </button>
            ))}
          </div>

          <div className="flex flex-col gap-3">
            {aiRecommendations.length === 0 && <p className="text-sm text-text-muted">No AI recommendations yet for this loan.</p>}
            {aiRecommendations.map((r) => (
              <div key={r.id} className="rounded-lg border border-info/30 bg-info-soft/40 p-3.5">
                <div className="flex items-center justify-between mb-1.5">
                  <span className="text-xs font-semibold uppercase tracking-wide text-info">{r.recommendationType.replace(/_/g, ' ')}</span>
                  <StatusBadge value={r.reviewerDecision} />
                </div>
                <p className="text-sm text-ink whitespace-pre-wrap">{r.responseText}</p>
                <p className="mt-2 text-[11px] text-text-muted font-mono-data">
                  model={r.modelName} · generated {new Date(r.createdAt).toLocaleString()}
                </p>
                {r.reviewerDecision === 'PENDING' && (
                  <div className="mt-2.5 flex gap-2">
                    <button onClick={() => decide(r.id, 'ACCEPTED')} className="rounded bg-pass px-3 py-1 text-xs font-medium text-white hover:opacity-90">Accept</button>
                    <button onClick={() => decide(r.id, 'REJECTED')} className="rounded bg-critical px-3 py-1 text-xs font-medium text-white hover:opacity-90">Reject</button>
                  </div>
                )}
              </div>
            ))}
          </div>
        </Card>
      )}

      {isReviewer && openExceptionId && (
        <Card title="Reviewer actions">
          <form onSubmit={submitComment} className="mb-4 flex gap-2">
            <input
              value={comment}
              onChange={(e) => setComment(e.target.value)}
              placeholder="Add a reviewer comment…"
              className="flex-1 rounded-md border border-line px-3 py-1.5 text-sm outline-none focus:border-brass"
            />
            <button type="submit" className="rounded-md border border-line px-3 py-1.5 text-sm hover:bg-line/40">Comment</button>
          </form>

          <form onSubmit={submitFieldEdit} className="mb-4 flex gap-2">
            <select value={editField} onChange={(e) => setEditField(e.target.value)} className="rounded-md border border-line px-3 py-1.5 text-sm">
              <option value="">Edit field…</option>
              <option value="payment_status">payment_status</option>
              <option value="borrower_state">borrower_state</option>
              <option value="document_status">document_status</option>
              <option value="current_balance">current_balance</option>
              <option value="credit_grade">credit_grade</option>
              <option value="days_past_due">days_past_due</option>
            </select>
            <input
              value={editValue}
              onChange={(e) => setEditValue(e.target.value)}
              placeholder="New value"
              className="flex-1 rounded-md border border-line px-3 py-1.5 text-sm outline-none focus:border-brass"
            />
            <button type="submit" className="rounded-md border border-line px-3 py-1.5 text-sm hover:bg-line/40">Save edit</button>
          </form>

          <div className="flex gap-2">
            <button onClick={() => decision('approve')} className="rounded-md bg-pass px-4 py-2 text-sm font-medium text-white hover:opacity-90">Approve</button>
            <button onClick={() => decision('reject')} className="rounded-md bg-critical px-4 py-2 text-sm font-medium text-white hover:opacity-90">Reject</button>
            <button onClick={() => decision('request-correction')} className="rounded-md bg-warning px-4 py-2 text-sm font-medium text-white hover:opacity-90">Request correction</button>
          </div>
        </Card>
      )}

      <Card title="Reviewer history">
        <div className="flex flex-col gap-2">
          {reviewHistory.length === 0 && <p className="text-sm text-text-muted">No reviewer actions yet.</p>}
          {reviewHistory.map((h) => (
            <div key={h.id} className="flex items-start gap-3 border-b border-line pb-2 last:border-0 text-sm">
              <StatusBadge value={h.actionType} />
              <div className="flex-1">
                {h.commentText && <p className="text-ink">{h.commentText}</p>}
                {h.fieldName && <p className="font-mono-data text-xs text-text-muted">{h.fieldName}: {h.oldValue} → {h.newValue}</p>}
                <p className="text-xs text-text-muted">{h.reviewerEmail} · {new Date(h.createdAt).toLocaleString()}</p>
              </div>
            </div>
          ))}
        </div>
      </Card>
    </div>
  )
}
