/** The one signature visual element: a brass seal used only on verified records. */
export default function VerificationSeal({ hash, verifiedAt }) {
  const short = hash ? `${hash.slice(0, 8)}…${hash.slice(-6)}` : '—'
  return (
    <div className="flex items-center gap-3 rounded-lg border border-brass/40 bg-brass-soft/60 px-4 py-3">
      <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full border-2 border-brass text-brass">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5">
          <path d="M20 6 9 17l-5-5" />
        </svg>
      </div>
      <div className="min-w-0">
        <p className="text-xs uppercase tracking-wider text-brass font-semibold">Verified record</p>
        <p className="font-mono-data text-sm text-ink truncate" title={hash}>{short}</p>
        {verifiedAt && (
          <p className="text-xs text-text-muted">{new Date(verifiedAt).toLocaleString()}</p>
        )}
      </div>
    </div>
  )
}
