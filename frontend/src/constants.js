export const ROLE_LABELS = {
  ADMIN: 'Administrator',
  ADVISOR: 'Advisor / Instructor',
  CLASS_REP: 'Class Representative',
  STUDENT: 'Student'
}

export const STATUS_LABELS = {
  PENDING_FIRST: 'Pending first-tier review',
  PENDING_SECOND: 'Pending second-tier review',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  RETURNED: 'Returned for revision'
}

export const STATUS_SHORT = {
  PENDING_FIRST: 'First-tier',
  PENDING_SECOND: 'Second-tier',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  RETURNED: 'Returned'
}

export const STATUS_TAG_TYPES = {
  PENDING_FIRST: 'warning',
  PENDING_SECOND: 'primary',
  APPROVED: 'success',
  REJECTED: 'danger',
  RETURNED: 'info'
}

export const REVIEW_ACTION_LABELS = {
  SUBMIT: 'Submitted',
  RESUBMIT: 'Resubmitted',
  FIRST_APPROVE: 'First-tier approved',
  FIRST_REJECT: 'First-tier rejected',
  FIRST_RETURN: 'First-tier returned for revision',
  SECOND_APPROVE: 'Second-tier approved',
  SECOND_REJECT: 'Second-tier rejected',
  SECOND_RETURN: 'Second-tier returned for revision'
}

export const DECISION_LABELS = {
  APPROVE: 'Approve',
  REJECT: 'Reject',
  RETURN: 'Return for revision'
}

export function formatDateTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value).replace('T', ' ')
  return new Intl.DateTimeFormat('en-GB', {
    year: 'numeric',
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(date)
}

export function formatPoints(value, fallback = '—') {
  if (value === null || value === undefined || value === '') return fallback
  const number = Number(value)
  if (Number.isNaN(number)) return value
  return number.toFixed(2)
}

export function formatFileSize(bytes) {
  if (!bytes && bytes !== 0) return '—'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}

export function initials(name) {
  if (!name) return '?'
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase())
    .join('')
}
