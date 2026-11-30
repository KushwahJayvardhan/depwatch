import type { FreshnessStatus } from '../api/client'

const STYLES: Record<FreshnessStatus, string> = {
  UP_TO_DATE:    'badge badge-green',
  PATCH_BEHIND:  'badge badge-yellow',
  MINOR_BEHIND:  'badge badge-orange',
  MAJOR_BEHIND:  'badge badge-red',
  UNKNOWN:       'badge badge-gray',
}

const LABELS: Record<FreshnessStatus, string> = {
  UP_TO_DATE:    'Up to date',
  PATCH_BEHIND:  'Patch behind',
  MINOR_BEHIND:  'Minor behind',
  MAJOR_BEHIND:  'Major behind',
  UNKNOWN:       'Unknown',
}

interface Props {
  status: FreshnessStatus
  vulnerable: boolean
}

export function StatusBadge({ status, vulnerable }: Props) {
  return (
    <span className={STYLES[status]}>
      {LABELS[status]}
      {vulnerable && <span className="badge badge-vuln" title="Known vulnerabilities"> ⚠ CVE</span>}
    </span>
  )
}
