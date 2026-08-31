const STYLES = {
  PASS: 'bg-pass-soft text-pass',
  VALID: 'bg-pass-soft text-pass',
  VERIFIED: 'bg-pass-soft text-pass',
  FAIL: 'bg-critical-soft text-critical',
  CRITICAL: 'bg-critical-soft text-critical',
  EXCEPTION: 'bg-critical-soft text-critical',
  REJECTED: 'bg-critical-soft text-critical',
  WARNING: 'bg-warning-soft text-warning',
  CORRECTION_REQUESTED: 'bg-warning-soft text-warning',
  INFO: 'bg-info-soft text-info',
  PENDING_VALIDATION: 'bg-info-soft text-info',
  OPEN: 'bg-warning-soft text-warning',
  IN_REVIEW: 'bg-info-soft text-info',
  APPROVED: 'bg-pass-soft text-pass',
  ACCEPTED: 'bg-pass-soft text-pass',
  EDITED: 'bg-info-soft text-info',
}

export default function StatusBadge({ value, className = '' }) {
  if (!value) return null
  const style = STYLES[value] || 'bg-line text-text-muted'
  return (
    <span
      className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium font-mono-data tracking-wide ${style} ${className}`}
    >
      {value.replace(/_/g, ' ')}
    </span>
  )
}
