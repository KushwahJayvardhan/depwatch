import { render, screen, fireEvent } from '@testing-library/react'
import { describe, it, expect, vi } from 'vitest'
import { DependencyTable } from '../components/DependencyTable'
import type { Dependency } from '../api/client'

const DEPS: Dependency[] = [
  { id: 1, name: 'react', currentVersion: '17.0.0', latestVersion: '18.2.0',
    status: 'MAJOR_BEHIND', vulnerable: false, vulnIds: [] },
  { id: 2, name: 'lodash', currentVersion: '4.17.20', latestVersion: '4.17.21',
    status: 'PATCH_BEHIND', vulnerable: true, vulnIds: ['GHSA-1234'] },
  { id: 3, name: 'axios', currentVersion: '1.6.0', latestVersion: '1.6.0',
    status: 'UP_TO_DATE', vulnerable: false, vulnIds: [] },
]

describe('DependencyTable', () => {
  it('renders all rows', () => {
    render(<DependencyTable deps={DEPS} isLoading={false} onFilterChange={vi.fn()} />)
    expect(screen.getByText('react')).toBeInTheDocument()
    expect(screen.getByText('lodash')).toBeInTheDocument()
    expect(screen.getByText('axios')).toBeInTheDocument()
  })

  it('shows loading state', () => {
    render(<DependencyTable deps={[]} isLoading={true} onFilterChange={vi.fn()} />)
    expect(screen.getByText(/Loading/i)).toBeInTheDocument()
  })

  it('shows empty state when no deps match', () => {
    render(<DependencyTable deps={[]} isLoading={false} onFilterChange={vi.fn()} />)
    expect(screen.getByText(/No dependencies/i)).toBeInTheDocument()
  })

  it('calls onFilterChange when status filter changes', () => {
    const onFilterChange = vi.fn()
    render(<DependencyTable deps={DEPS} isLoading={false} onFilterChange={onFilterChange} />)
    const select = screen.getByRole('combobox')
    fireEvent.change(select, { target: { value: 'MAJOR_BEHIND' } })
    expect(onFilterChange).toHaveBeenCalledWith('MAJOR_BEHIND', undefined)
  })

  it('calls onFilterChange when vulnerable checkbox toggled', () => {
    const onFilterChange = vi.fn()
    render(<DependencyTable deps={DEPS} isLoading={false} onFilterChange={onFilterChange} />)
    const checkbox = screen.getByLabelText(/Vulnerable only/i)
    fireEvent.click(checkbox)
    expect(onFilterChange).toHaveBeenCalledWith('', true)
  })
})
