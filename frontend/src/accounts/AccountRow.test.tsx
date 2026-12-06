import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import type { Account } from '../api/types'
import { account } from '../test/fixtures'
import { AccountRow } from './AccountRow'

function renderRow(row: Account, { readOnly = false, busy = false } = {}) {
  const onUpload = vi.fn()
  const onRemove = vi.fn()
  render(
    <ul>
      <AccountRow account={row} readOnly={readOnly} busy={busy} onUpload={onUpload} onRemove={onRemove} />
    </ul>,
  )
  return { onUpload, onRemove }
}

afterEach(() => {
  vi.restoreAllMocks()
})

describe('AccountRow', () => {
  it('shows the provider, its status and the statement with its date', () => {
    renderRow(account('Barclays', 'UPLOADED', 'barclays.pdf'))

    const row = within(screen.getByRole('listitem', { name: 'Barclays' }))
    expect(row.getByText('Uploaded')).toBeInTheDocument()
    expect(row.getByText('barclays.pdf')).toBeInTheDocument()
    expect(row.getByText('dated 5 Nov 2026')).toBeInTheDocument()
  })

  it('offers Upload when there is no statement yet', async () => {
    const { onUpload } = renderRow(account('HSBC', 'MISSING'))

    await userEvent.click(screen.getByRole('button', { name: 'Upload' }))

    expect(onUpload).toHaveBeenCalledOnce()
    expect(screen.queryByRole('button', { name: 'Replace' })).not.toBeInTheDocument()
  })

  it('offers Replace when there is a statement', async () => {
    const { onUpload } = renderRow(account('Vanguard', 'OUTDATED', 'old.pdf'))

    await userEvent.click(screen.getByRole('button', { name: 'Replace' }))

    expect(onUpload).toHaveBeenCalledOnce()
  })

  it('removes without asking when there is no statement to lose', async () => {
    const confirm = vi.spyOn(window, 'confirm')
    const { onRemove } = renderRow(account('HSBC', 'MISSING'))

    await userEvent.click(screen.getByRole('button', { name: 'Remove HSBC' }))

    expect(confirm).not.toHaveBeenCalled()
    expect(onRemove).toHaveBeenCalledOnce()
  })

  it('asks before removing an account with a statement, and removes it once confirmed', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true)
    const { onRemove } = renderRow(account('Barclays', 'UPLOADED', 'a.pdf'))

    await userEvent.click(screen.getByRole('button', { name: 'Remove Barclays' }))

    expect(confirm).toHaveBeenCalledWith('Remove Barclays? Its statement will be discarded.')
    expect(onRemove).toHaveBeenCalledOnce()
  })

  it('keeps the account when the client declines', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(false)
    const { onRemove } = renderRow(account('Barclays', 'UPLOADED', 'a.pdf'))

    await userEvent.click(screen.getByRole('button', { name: 'Remove Barclays' }))

    expect(onRemove).not.toHaveBeenCalled()
  })

  it('offers no actions once read-only', () => {
    renderRow(account('Barclays', 'UPLOADED', 'a.pdf'), { readOnly: true })

    expect(screen.queryByRole('button')).not.toBeInTheDocument()
  })

  it('disables its actions while a change is in flight', () => {
    renderRow(account('Barclays', 'UPLOADED', 'a.pdf'), { busy: true })

    expect(screen.getByRole('button', { name: 'Replace' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Remove Barclays' })).toBeDisabled()
  })
})
