import { PieChart, Pie, Cell, Tooltip, Legend, ResponsiveContainer } from 'recharts'
import type { Dependency, FreshnessStatus } from '../api/client'

const COLORS: Record<FreshnessStatus, string> = {
  UP_TO_DATE:    '#22c55e',
  PATCH_BEHIND:  '#eab308',
  MINOR_BEHIND:  '#f97316',
  MAJOR_BEHIND:  '#ef4444',
  UNKNOWN:       '#94a3b8',
}

const LABELS: Record<FreshnessStatus, string> = {
  UP_TO_DATE:    'Up to date',
  PATCH_BEHIND:  'Patch behind',
  MINOR_BEHIND:  'Minor behind',
  MAJOR_BEHIND:  'Major behind',
  UNKNOWN:       'Unknown',
}

export function StatusChart({ deps }: { deps: Dependency[] }) {
  const counts = deps.reduce<Record<string, number>>((acc, d) => {
    acc[d.status] = (acc[d.status] ?? 0) + 1
    return acc
  }, {})

  const data = (Object.keys(COLORS) as FreshnessStatus[])
    .filter(s => counts[s])
    .map(s => ({ name: LABELS[s], value: counts[s], key: s }))

  if (!data.length) return null

  return (
    <ResponsiveContainer width="100%" height={260}>
      <PieChart>
        <Pie data={data} dataKey="value" nameKey="name" cx="50%" cy="50%" outerRadius={90}
             stroke="transparent">
          {data.map(entry => (
            <Cell key={entry.key} fill={COLORS[entry.key as FreshnessStatus]} />
          ))}
        </Pie>
        <Tooltip
          contentStyle={{
            background: '#161b22',
            border: '1px solid #30363d',
            borderRadius: 8,
            color: '#e6edf3',
            fontSize: '0.85rem',
          }}
          itemStyle={{ color: '#e6edf3' }}
          cursor={{ fill: 'rgba(255,255,255,.04)' }}
        />
        <Legend
          wrapperStyle={{ fontSize: '0.8rem', color: '#8b949e' }}
        />
      </PieChart>
    </ResponsiveContainer>
  )
}
