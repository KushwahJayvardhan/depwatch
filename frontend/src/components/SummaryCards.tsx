import type { ProjectSummary } from '../api/client'

export function SummaryCards({ project }: { project: ProjectSummary }) {
  return (
    <div className="summary-cards">
      <Card label="Total"        value={project.total}       color="blue"   />
      <Card label="Outdated"     value={project.outdated}    color="orange" />
      <Card label="Major behind" value={project.majorBehind} color="red"    />
      <Card label="Vulnerable"   value={project.vulnerable}  color="purple" />
    </div>
  )
}

function Card({ label, value, color }: { label: string; value: number; color: string }) {
  return (
    <div className={`summary-card summary-card--${color}`}>
      <div className="summary-card__value">{value}</div>
      <div className="summary-card__label">{label}</div>
    </div>
  )
}
