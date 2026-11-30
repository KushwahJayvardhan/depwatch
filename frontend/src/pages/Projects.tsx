import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { api, type ProjectSummary, type Dependency } from '../api/client'
import { UploadDropzone } from '../components/UploadDropzone'
import { StatusBadge } from '../components/StatusBadge'

const OUTDATED = new Set(['MAJOR_BEHIND', 'MINOR_BEHIND', 'PATCH_BEHIND'])

function ProjectDepPanel({ projectId }: { projectId: number }) {
  const { data: deps = [], isLoading } = useQuery<Dependency[]>({
    queryKey: ['deps-panel', projectId],
    queryFn: () => api.get<Dependency[]>(`/api/projects/${projectId}/dependencies`).then(r => r.data),
  })

  if (isLoading) return <tr className="dep-panel-row"><td colSpan={8}><p className="dep-panel-loading">Loading…</p></td></tr>

  const outdated = deps.filter(d => OUTDATED.has(d.status))
  const vulnerable = deps.filter(d => d.vulnerable)
  // unique set so a dep that is both outdated+vuln doesn't appear twice
  const combined = [...new Map([...outdated, ...vulnerable].map(d => [d.id, d])).values()]
    .sort((a, b) => {
      // sort: vulnerable first, then by severity (major > minor > patch)
      if (a.vulnerable !== b.vulnerable) return a.vulnerable ? -1 : 1
      const order = ['MAJOR_BEHIND', 'MINOR_BEHIND', 'PATCH_BEHIND', 'UNKNOWN', 'UP_TO_DATE']
      return order.indexOf(a.status) - order.indexOf(b.status)
    })

  if (combined.length === 0) {
    return (
      <tr className="dep-panel-row">
        <td colSpan={8}>
          <div className="dep-panel dep-panel--clean">
            ✓ All dependencies are up to date and have no known vulnerabilities.
          </div>
        </td>
      </tr>
    )
  }

  return (
    <tr className="dep-panel-row">
      <td colSpan={8}>
        <div className="dep-panel">
          <div className="dep-panel__legend">
            {outdated.length > 0 && <span className="dep-panel__stat dep-panel__stat--outdated">⬆ {outdated.length} outdated</span>}
            {vulnerable.length > 0 && <span className="dep-panel__stat dep-panel__stat--vuln">⚠ {vulnerable.length} vulnerable</span>}
          </div>
          <table className="dep-inline-table">
            <thead>
              <tr>
                <th>Package</th>
                <th>Current</th>
                <th>Update to</th>
                <th>Status</th>
                <th>CVEs</th>
              </tr>
            </thead>
            <tbody>
              {combined.map(d => (
                <tr key={d.id} className={d.vulnerable ? 'dep-inline-table__row--vuln' : ''}>
                  <td className="dep-inline-name">{d.name}</td>
                  <td>
                    {OUTDATED.has(d.status)
                      ? <span className="dep-version--old">{d.currentVersion ?? '—'}</span>
                      : (d.currentVersion ?? '—')
                    }
                  </td>
                  <td>
                    {OUTDATED.has(d.status) && d.latestVersion
                      ? <span className="dep-upgrade-cell"><span className="dep-upgrade__arrow">→</span><span className="dep-version--new">{d.latestVersion}</span></span>
                      : (d.latestVersion ?? '—')
                    }
                  </td>
                  <td><StatusBadge status={d.status} vulnerable={false} /></td>
                  <td>
                    {d.vulnIds.length > 0
                      ? <span className="dep-cve-list">{d.vulnIds.map(v => <span key={v} className="dep-cve-id">{v}</span>)}</span>
                      : '—'
                    }
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </td>
    </tr>
  )
}

export function ProjectsPage() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [expandedId, setExpandedId] = useState<number | null>(null)

  const { data: projects = [], isLoading, isError } = useQuery<ProjectSummary[]>({
    queryKey: ['projects'],
    queryFn: () => api.get<ProjectSummary[]>('/api/projects').then(r => r.data),
  })

  const uploadMutation = useMutation({
    mutationFn: ({ file, name }: { file: File; name: string }) => {
      const form = new FormData()
      form.append('file', file, file.name)
      form.append('projectName', name)
      return api.post<ProjectSummary>('/api/projects', form)
    },
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['projects'] }),
  })

  const deleteMutation = useMutation({
    mutationFn: (id: number) => api.delete(`/api/projects/${id}`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['projects'] }),
  })

  if (isLoading) return <p>Loading projects…</p>
  if (isError)   return <p className="error">Failed to load projects.</p>

  return (
    <main className="projects-page">
      <h1>Your projects</h1>

      <UploadDropzone
        onUpload={(file, name) => uploadMutation.mutate({ file, name })}
        loading={uploadMutation.isPending}
      />
      {uploadMutation.isError && (
        <p className="error">Upload failed. Check the file and try again.</p>
      )}

      {projects.length === 0 ? (
        <p>No projects yet. Upload a manifest to get started.</p>
      ) : (
        <table className="projects-table">
          <thead>
            <tr>
              <th></th>
              <th>Name</th><th>Ecosystem</th><th>Total</th>
              <th>Outdated</th><th>Major</th><th>Vulnerable</th>
              <th>Last scanned</th><th></th>
            </tr>
          </thead>
          <tbody>
            {projects.map(p => {
              const isExpanded = expandedId === p.id
              const hasIssues = p.outdated > 0 || p.vulnerable > 0
              return (
                <>
                  <tr
                    key={p.id}
                    className={`projects-table__row ${isExpanded ? 'projects-table__row--expanded' : ''}`}
                  >
                    <td>
                      {hasIssues && (
                        <button
                          className="btn-expand"
                          onClick={() => setExpandedId(isExpanded ? null : p.id)}
                          title={isExpanded ? 'Hide details' : 'Show outdated & vulnerable deps'}
                          aria-expanded={isExpanded}
                        >
                          {isExpanded ? '▲' : '▼'}
                        </button>
                      )}
                    </td>
                    <td
                      className="projects-table__name"
                      onClick={() => navigate(`/projects/${p.id}`)}
                      title="Open full detail view"
                    >
                      {p.name}
                    </td>
                    <td>{p.ecosystem}</td>
                    <td>{p.total}</td>
                    <td className={p.outdated > 0 ? 'col-warn' : ''}>{p.outdated}</td>
                    <td className={p.majorBehind > 0 ? 'col-danger' : ''}>{p.majorBehind}</td>
                    <td className={p.vulnerable > 0 ? 'col-vuln' : ''}>{p.vulnerable}</td>
                    <td>{p.lastScannedAt ? new Date(p.lastScannedAt).toLocaleString() : '—'}</td>
                    <td>
                      <button
                        className="btn-danger"
                        onClick={e => { e.stopPropagation(); deleteMutation.mutate(p.id) }}
                      >Delete</button>
                    </td>
                  </tr>
                  {isExpanded && <ProjectDepPanel key={`panel-${p.id}`} projectId={p.id} />}
                </>
              )
            })}
          </tbody>
        </table>
      )}
    </main>
  )
}
