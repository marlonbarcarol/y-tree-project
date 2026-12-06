import { render, screen, within } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import type { Blocker } from '../api/types'
import { StatusLine } from './StatusLine'

describe('StatusLine', () => {
  it('announces progress and success politely', () => {
    const { rerender } = render(<StatusLine notice={{ kind: 'progress', text: 'Submitting…' }} blockers={[]} />)
    expect(screen.getByRole('status')).toHaveTextContent('Submitting…')

    rerender(<StatusLine notice={{ kind: 'success', text: 'Submitted.' }} blockers={[]} />)
    expect(screen.getByRole('status')).toHaveTextContent('Submitted.')
  })

  it('announces a failure straight away, as an alert', () => {
    render(<StatusLine notice={{ kind: 'error', text: 'Could not reach the server.' }} blockers={[]} />)

    expect(screen.getByRole('alert')).toHaveTextContent('Could not reach the server.')
    expect(screen.queryByRole('status')).not.toBeInTheDocument()
  })

  it('lists the blockers the server gave for a rejected submit', () => {
    const blockers: Blocker[] = [
      { reason: 'MISSING', accountId: 'hsbc', message: 'HSBC has no statement.' },
      { reason: 'OUTDATED', accountId: 'vanguard', message: "Vanguard's statement is more than 3 months old." },
    ]
    render(<StatusLine notice={{ kind: 'error', text: 'Not ready to submit.' }} blockers={blockers} />)

    const listed = within(screen.getByRole('alert'))
      .getAllByRole('listitem')
      .map((item) => item.textContent)
    expect(listed).toEqual(['HSBC has no statement.', "Vanguard's statement is more than 3 months old."])
  })

  it('stays empty when there is nothing to say', () => {
    render(<StatusLine notice={null} blockers={[]} />)

    expect(screen.getByRole('status')).toBeEmptyDOMElement()
  })
})
