import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { Account } from '../api/types'
import { account } from '../test/fixtures'
import { readinessOf } from './readiness'
import { SubmitBar } from './SubmitBar'

function renderBar(accounts: Account[], busy = false) {
  const onAddProviders = vi.fn()
  const onSubmit = vi.fn()
  render(
    <SubmitBar readiness={readinessOf(accounts)} busy={busy} onAddProviders={onAddProviders} onSubmit={onSubmit} />,
  )
  return { onAddProviders, onSubmit }
}

describe('SubmitBar', () => {
  it('lets the client submit once every account is ready', async () => {
    const { onSubmit } = renderBar([account('Barclays', 'UPLOADED', 'a.pdf')])

    await userEvent.click(screen.getByRole('button', { name: 'Submit' }))

    expect(onSubmit).toHaveBeenCalledOnce()
    expect(screen.queryByText(/Before you can submit/)).not.toBeInTheDocument()
  })

  it('keeps Submit disabled and lists what still needs a statement', () => {
    renderBar([
      account('Barclays', 'UPLOADED', 'a.pdf'),
      account('HSBC', 'MISSING'),
      account('Vanguard', 'OUTDATED', 'old.pdf'),
    ])

    expect(screen.getByRole('button', { name: 'Submit' })).toBeDisabled()
    expect(
      screen.getByText(
        'Before you can submit: HSBC (missing), Vanguard (outdated). Statements must be dated within the last 3 months.',
      ),
    ).toBeInTheDocument()
  })

  it('asks for providers first when the client has none', () => {
    renderBar([])

    expect(screen.getByRole('button', { name: 'Submit' })).toBeDisabled()
    expect(screen.getByText('Add the providers you hold money with before you can submit.')).toBeInTheDocument()
  })

  it('opens the provider picker', async () => {
    const { onAddProviders } = renderBar([])

    await userEvent.click(screen.getByRole('button', { name: '+ Add provider' }))

    expect(onAddProviders).toHaveBeenCalledOnce()
  })

  it('disables both buttons while a change is in flight', () => {
    renderBar([account('Barclays', 'UPLOADED', 'a.pdf')], true)

    expect(screen.getByRole('button', { name: 'Submit' })).toBeDisabled()
    expect(screen.getByRole('button', { name: '+ Add provider' })).toBeDisabled()
  })
})
