import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { StatusFilterSelect } from './StatusFilterSelect'

describe('StatusFilterSelect', () => {
  it('offers every status, and all of them', () => {
    render(<StatusFilterSelect value="ALL" onChange={vi.fn()} />)

    const options = screen.getAllByRole('option').map((option) => option.textContent)
    expect(options).toEqual(['All statuses', 'Missing', 'Outdated', 'Uploaded'])
    expect(screen.getByLabelText('Filter')).toHaveValue('ALL')
  })

  it('reports the status the client picks', async () => {
    const onChange = vi.fn()
    render(<StatusFilterSelect value="ALL" onChange={onChange} />)

    await userEvent.selectOptions(screen.getByLabelText('Filter'), 'Outdated')

    expect(onChange).toHaveBeenCalledWith('OUTDATED')
  })
})
