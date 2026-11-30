import { useState } from 'react'
import type { Dependency, FreshnessStatus } from '../api/client'
import { StatusBadge } from './StatusBadge'

interface Props {
  deps: Dependency[]
  isLoading: boolean
  onFilterChange: (status: FreshnessStatus | '', vulnerable: boolean | undefined) => void
}

const STATUSES: Array<{ value: FreshnessStatus | ''; label: string }> = [
  { value: '', label: 'All' },
  { value: 'MAJOR_BEHIND', label: 'Major behind' },
  { value: 'MINOR_BEHIND', label: 'Minor behind' },
  { value: 'PATCH_BEHIND', label: 'Patch behind' },
  { value: 'UP_TO_DATE',   label: 'Up to date' },
  { value: 'UNKNOWN',      label: 'Unknown' },
]

const OUTDATED_STATUSES: FreshnessStatus[] = ['MAJOR_BEHIND', 'MINOR_BEHIND', 'PATCH_BEHIND']

function isOutdated(d: Dependency) {
  return OUTDATED_STATUSES.includes(d.status)
}

function CopyButton({ text }: { text: string }) {
  const [copied, setCopied] = useState(false)
  const copy = () => {
    navigator.clipboard.writeText(text).then(() => {
      setCopied(true)
      setTimeout(() => setCopied(false), 1500)
    })
  }
  return (
    <button className="copy-btn" onClick={copy} title="Copy version">
      {copied ? '✓' : '⎘'}
    </button>
  )
}

export function DependencyTable({ deps, isLoading, onFilterChange }: Props) {
  const [status, setStatus] = useState<FreshnessStatus | ''>('')
  const [vulnOnly, setVulnOnly] = useState(false)
  const [outdatedOnly, setOutdatedOnly] = useState(false)
  const [sortField, setSortField] = useState<keyof Dependency>('name')
  const [sortAsc, setSortAsc] = useState(true)

  const updateFilter = (s: FreshnessStatus | '', v: boolean) => {
    setStatus(s)
    setVulnOnly(v)
    onFilterChange(s, v || undefined)
  }

  const toggleOutdated = (checked: boolean) => {
    setOutdatedOnly(checked)
    if (checked) {
      // Clear the status dropdown — we'll filter client-side
      setStatus('')
      onFilterChange('', vulnOnly || undefined)
    }
  }

  const toggleSort = (field: keyof Dependency) => {
    if (sortField === field) setSortAsc(a => !a)
    else { setSortField(field); setSortAsc(true) }
  }

  const filtered = outdatedOnly ? deps.filter(isOutdated) : deps

  const sorted = [...filtered].sort((a, b) => {
    const av = a[sortField] ?? ''
    const bv = b[sortField] ?? ''
    const cmp = String(av).localeCompare(String(bv))
    return sortAsc ? cmp : -cmp
  })

  const outdatedCount = deps.filter(isOutdated).length

  if (isLoading) return <p>Loading dependencies…</p>
  if (!deps.length) return <p className="empty">No dependencies match the current filter.</p>

  return (
    <div>
      <div className="dep-filters">
        <select
          value={status}
          disabled={outdatedOnly}
          onChange={e => updateFilter(e.target.value as FreshnessStatus | '', vulnOnly)}
        >
          {STATUSES.map(s => <option key={s.value} value={s.value}>{s.label}</option>)}
        </select>
        <label>
          <input
            type="checkbox"
            checked={vulnOnly}
            onChange={e => updateFilter(status, e.target.checked)}
          />
          {' '}Vulnerable only
        </label>
        <label className="dep-filters__outdated-toggle">
          <input
            type="checkbox"
            checked={outdatedOnly}
            onChange={e => toggleOutdated(e.target.checked)}
          />
          {' '}Outdated only
          {outdatedCount > 0 && (
            <span className="dep-filters__outdated-count">{outdatedCount}</span>
          )}
        </label>
      </div>

      {outdatedOnly && outdatedCount > 0 && (
        <p className="dep-upgrade-hint">
          {outdatedCount} {outdatedCount === 1 ? 'dependency needs' : 'dependencies need'} updating.
          The <strong>Update to</strong> column shows the version to replace with.
        </p>
      )}

      <table className="dep-table">
        <thead>
          <tr>
            <Th label="Package"    field="name"           current={sortField} asc={sortAsc} onSort={toggleSort} />
            <Th label="Current"    field="currentVersion" current={sortField} asc={sortAsc} onSort={toggleSort} />
            <Th label="Update to"  field="latestVersion"  current={sortField} asc={sortAsc} onSort={toggleSort} />
            <Th label="Status"     field="status"         current={sortField} asc={sortAsc} onSort={toggleSort} />
          </tr>
        </thead>
        <tbody>
          {sorted.map(d => {
            const outdated = isOutdated(d)
            return (
              <tr key={d.id} className={d.vulnerable ? 'dep-table__row--vuln' : ''}>
                <td>{d.name}</td>
                <td>
                  {outdated
                    ? <span className="dep-version dep-version--old">{d.currentVersion ?? '—'}</span>
                    : (d.currentVersion ?? '—')
                  }
                </td>
                <td>
                  {outdated && d.latestVersion
                    ? (
                      <span className="dep-upgrade">
                        <span className="dep-upgrade__arrow">→</span>
                        <span className="dep-version dep-version--new">{d.latestVersion}</span>
                        <CopyButton text={d.latestVersion} />
                      </span>
                    )
                    : (d.latestVersion ?? '—')
                  }
                </td>
                <td><StatusBadge status={d.status} vulnerable={d.vulnerable} /></td>
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}

function Th({ label, field, current, asc, onSort }: {
  label: string; field: keyof Dependency; current: keyof Dependency; asc: boolean;
  onSort: (f: keyof Dependency) => void
}) {
  const active = field === current
  return (
    <th className={`sortable ${active ? 'sortable--active' : ''}`} onClick={() => onSort(field)}>
      {label} {active ? (asc ? '↑' : '↓') : ''}
    </th>
  )
}
