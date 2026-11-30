import { useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { api, type Dependency, type FreshnessStatus, type ProjectSummary } from '../api/client'
import { SummaryCards } from '../components/SummaryCards'
import { DependencyTable } from '../components/DependencyTable'
import { StatusChart } from '../components/StatusChart'

export function ProjectDetailPage() {
  const { id } = useParams<{ id: string }>()
  const projectId = Number(id)
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const [status, setStatus] = useState<FreshnessStatus | ''>('')
  const [vulnerable, setVulnerable] = useState<boolean | undefined>(undefined)

  const { data: project } = useQuery<ProjectSummary>({
    queryKey: ['project', projectId],
    queryFn: () => api.get<ProjectSummary[]>('/api/projects')
      .then(r => r.data.find(p => p.id === projectId)!),
  })

  const { data: deps = [], isLoading, isError } = useQuery<Dependency[]>({
    queryKey: ['deps', projectId, status, vulnerable],
    queryFn: () => api.get<Dependency[]>(`/api/projects/${projectId}/dependencies`, {
      params: {
        ...(status ? { status } : {}),
        ...(vulnerable !== undefined ? { vulnerable } : {}),
      }
    }).then(r => r.data),
  })

  // All deps (no filter) for the chart
  const { data: allDeps = [] } = useQuery<Dependency[]>({
    queryKey: ['deps', projectId, '', undefined],
    queryFn: () => api.get<Dependency[]>(`/api/projects/${projectId}/dependencies`).then(r => r.data),
  })

  const rescanMutation = useMutation({
    mutationFn: () => api.post(`/api/projects/${projectId}/rescan`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['deps', projectId] })
      queryClient.invalidateQueries({ queryKey: ['project', projectId] })
      queryClient.invalidateQueries({ queryKey: ['projects'] })
    },
  })

  if (isError) return <p className="error">Failed to load dependencies.</p>

  return (
    <main className="detail-page">
      <button className="btn-back" onClick={() => navigate('/projects')}>← Back</button>

      <div className="detail-page__header">
        <div>
          <h1>{project?.name ?? 'Loading…'}</h1>
          <p>Ecosystem: <strong>{project?.ecosystem}</strong></p>
          {project?.lastScannedAt && (
            <p>Last scanned: {new Date(project.lastScannedAt).toLocaleString()}</p>
          )}
        </div>
        <button
          className="btn-rescan"
          onClick={() => rescanMutation.mutate()}
          disabled={rescanMutation.isPending}
        >
          {rescanMutation.isPending ? 'Scanning…' : 'Rescan now'}
        </button>
      </div>

      {project && <SummaryCards project={project} />}
      {allDeps.length > 0 && <StatusChart deps={allDeps} />}

      <DependencyTable
        deps={deps}
        isLoading={isLoading}
        onFilterChange={(s, v) => { setStatus(s); setVulnerable(v) }}
      />
    </main>
  )
}
