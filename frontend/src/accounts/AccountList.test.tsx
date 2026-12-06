import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import type { Account } from '../api/types'
import { account } from '../test/fixtures'
import { AccountList } from './AccountList'

function renderList(accounts: Account[], hasAnyAccount = accounts.length > 0) {
  const onUpload = vi.fn()
  const onRemove = vi.fn()
  render(
    <AccountList
      accounts={accounts}
      hasAnyAccount={hasAnyAccount}
      readOnly={false}
      busy={false}
      onUpload={onUpload}
      onRemove={onRemove}
    />,
  )
  return { onUpload, onRemove }
}

describe('AccountList', () => {
  it('shows a row for each account, in the order given', () => {
    renderList([account('Barclays', 'UPLOADED', 'a.pdf'), account('HSBC', 'MISSING')])

    const rows = screen.getAllByRole('listitem').map((row) => row.getAttribute('aria-label'))
    expect(rows).toEqual(['Barclays', 'HSBC'])
  })

  it('says so when no account has the chosen status', () => {
    renderList([], true)

    expect(screen.getByText('No accounts with this status.')).toBeInTheDocument()
  })

  it('says nothing when the client has no accounts at all', () => {
    renderList([])

    expect(screen.queryByRole('listitem')).not.toBeInTheDocument()
  })

  it('reports which account to upload for or remove', async () => {
    const hsbc = account('HSBC', 'MISSING')
    const { onUpload, onRemove } = renderList([account('Monzo', 'MISSING'), hsbc])

    await userEvent.click(screen.getAllByRole('button', { name: 'Upload' })[1])
    await userEvent.click(screen.getByRole('button', { name: 'Remove HSBC' }))

    expect(onUpload).toHaveBeenCalledWith(hsbc)
    expect(onRemove).toHaveBeenCalledWith(hsbc)
  })
})
