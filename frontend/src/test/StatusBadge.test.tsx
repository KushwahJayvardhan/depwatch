import { render, screen } from '@testing-library/react'
import { describe, it, expect } from 'vitest'
import { StatusBadge } from '../components/StatusBadge'

describe('StatusBadge', () => {
  it('shows "Up to date" for UP_TO_DATE without vuln flag', () => {
    render(<StatusBadge status="UP_TO_DATE" vulnerable={false} />)
    expect(screen.getByText('Up to date')).toBeInTheDocument()
    expect(screen.queryByText(/CVE/)).not.toBeInTheDocument()
  })

  it('shows "Major behind" for MAJOR_BEHIND', () => {
    render(<StatusBadge status="MAJOR_BEHIND" vulnerable={false} />)
    expect(screen.getByText('Major behind')).toBeInTheDocument()
  })

  it('shows CVE badge when vulnerable', () => {
    render(<StatusBadge status="PATCH_BEHIND" vulnerable={true} />)
    expect(screen.getByText(/CVE/)).toBeInTheDocument()
  })

  it('renders all statuses without throwing', () => {
    const statuses = ['UP_TO_DATE', 'PATCH_BEHIND', 'MINOR_BEHIND', 'MAJOR_BEHIND', 'UNKNOWN'] as const
    for (const s of statuses) {
      const { unmount } = render(<StatusBadge status={s} vulnerable={false} />)
      unmount()
    }
  })
})
