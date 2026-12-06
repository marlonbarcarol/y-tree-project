import { fireEvent, render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { http, HttpResponse } from 'msw'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { HttpStatus } from '../api/HttpStatus'
import type { AccountsView } from '../api/types'
import { account, view } from '../test/fixtures'
import { server } from '../test/server'
import { ConnectAccountsPage } from './ConnectAccountsPage'

/** Serves these views from GET /api/accounts, one per call, repeating the last. */
function accountsServed(...views: AccountsView[]) {
  let call = 0
  server.use(http.get('/api/accounts', () => HttpResponse.json(views[Math.min(call++, views.length - 1)])))
}

function problem(status: number, detail: string, extra: object = {}) {
  return HttpResponse.json({ status, detail, ...extra }, { status })
}

afterEach(() => {
  vi.restoreAllMocks()
})

describe('Connect your accounts', () => {
  it('shows readiness and keeps Submit disabled while anything is Missing or Outdated', async () => {
    accountsServed(
      view(
        account('Barclays', 'UPLOADED', 'a.pdf'),
        account('HSBC', 'MISSING'),
        account('Vanguard', 'OUTDATED', 'old.pdf'),
      ),
    )
    render(<ConnectAccountsPage />)

    expect(await screen.findByText('1 of 3 ready')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Submit' })).toBeDisabled()
    expect(screen.getByText(/Before you can submit: HSBC \(missing\), Vanguard \(outdated\)/)).toBeInTheDocument()
  })

  it('shows the server’s blockers when it rejects a submit, and re-reads the accounts', async () => {
    let apiVersion: string | null = null
    accountsServed(view(account('Barclays', 'UPLOADED', 'a.pdf')), view(account('Barclays', 'OUTDATED', 'a.pdf')))
    server.use(
      http.post('/api/accounts/submit', ({ request }) => {
        apiVersion = request.headers.get('API-Version')
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, 'Some accounts still need a current statement.', {
          blockers: [
            { reason: 'OUTDATED', accountId: 'barclays', message: "Barclays's statement is more than 3 months old." },
          ],
        })
      }),
    )
    render(<ConnectAccountsPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Submit' }))

    const alert = await screen.findByRole('alert')
    expect(within(alert).getByText('Some accounts still need a current statement.')).toBeInTheDocument()
    expect(within(alert).getByText("Barclays's statement is more than 3 months old.")).toBeInTheDocument()
    expect(await screen.findByText('0 of 1 ready')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Submit' })).toBeDisabled()
    expect(apiVersion).toBe('1')
  })

  it('offers a retry when the accounts cannot be loaded', async () => {
    let calls = 0
    server.use(
      http.get('/api/accounts', () =>
        calls++ === 0
          ? problem(HttpStatus.INTERNAL_SERVER_ERROR, 'Something broke.')
          : HttpResponse.json(view(account('Barclays', 'UPLOADED', 'a.pdf'))),
      ),
    )
    render(<ConnectAccountsPage />)

    expect(await screen.findByText('Something broke.')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Try again' }))

    expect(await screen.findByText('1 of 1 ready')).toBeInTheDocument()
  })

  it('asks before removing an account with a statement, then removes it', async () => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValue(true)
    accountsServed(view(account('Barclays', 'UPLOADED', 'a.pdf'), account('HSBC', 'MISSING')))
    server.use(http.delete('/api/accounts/barclays', () => HttpResponse.json(view(account('HSBC', 'MISSING')))))
    render(<ConnectAccountsPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Remove Barclays' }))

    expect(confirm).toHaveBeenCalledWith('Remove Barclays? Its statement will be discarded.')
    expect(await screen.findByText('Removed Barclays.')).toBeInTheDocument()
    expect(screen.queryByRole('listitem', { name: 'Barclays' })).not.toBeInTheDocument()
  })

  it('keeps an account when the client cancels its removal', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(false)
    accountsServed(view(account('Barclays', 'UPLOADED', 'a.pdf')))
    render(<ConnectAccountsPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Remove Barclays' }))

    expect(screen.getByRole('listitem', { name: 'Barclays' })).toBeInTheDocument()
  })

  it('filters the list by status', async () => {
    accountsServed(view(account('Barclays', 'UPLOADED', 'a.pdf'), account('HSBC', 'MISSING')))
    render(<ConnectAccountsPage />)

    await userEvent.selectOptions(await screen.findByLabelText('Filter'), 'MISSING')

    expect(screen.getByRole('listitem', { name: 'HSBC' })).toBeInTheDocument()
    expect(screen.queryByRole('listitem', { name: 'Barclays' })).not.toBeInTheDocument()
  })

  it('keeps the upload dialog open with the reason when the server refuses the statement', async () => {
    accountsServed(view(account('HSBC', 'MISSING')))
    server.use(
      http.put('/api/accounts/hsbc/statement', () =>
        problem(HttpStatus.BAD_REQUEST, 'The statement date cannot be in the future.'),
      ),
    )
    render(<ConnectAccountsPage />)

    await userEvent.click(await screen.findByRole('button', { name: 'Upload' }))
    const dialog = screen.getByRole('dialog', { name: 'Upload a statement for HSBC' })
    await userEvent.type(within(dialog).getByLabelText('Statement file name'), 'hsbc.pdf')
    // jsdom can't type into a date input, so set the value as the browser would.
    fireEvent.change(within(dialog).getByLabelText('Date on the statement'), { target: { value: '2026-12-01' } })
    await userEvent.click(within(dialog).getByRole('button', { name: 'Upload' }))

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('The statement date cannot be in the future.')
    expect(screen.getByRole('dialog', { name: 'Upload a statement for HSBC' })).toBeInTheDocument()
  })

  it('offers only the providers the client does not hold, though the server lists them all', async () => {
    accountsServed(view(account('Barclays', 'UPLOADED', 'a.pdf'), account('HSBC', 'MISSING')))
    server.use(
      http.get('/api/providers', () =>
        HttpResponse.json(['Barclays', 'HSBC', 'Monzo'].map((name) => ({ id: name.toLowerCase(), name }))),
      ),
    )
    render(<ConnectAccountsPage />)

    await userEvent.click(await screen.findByRole('button', { name: '+ Add provider' }))
    const dialog = screen.getByRole('dialog', { name: 'Add providers' })

    expect(await within(dialog).findByRole('checkbox', { name: 'Monzo' })).toBeInTheDocument()
    expect(within(dialog).getAllByRole('checkbox')).toHaveLength(1)
  })

  it('says every provider is added when the client holds the whole catalogue', async () => {
    accountsServed(view(account('HSBC', 'MISSING')))
    server.use(http.get('/api/providers', () => HttpResponse.json([{ id: 'hsbc', name: 'HSBC' }])))
    render(<ConnectAccountsPage />)

    await userEvent.click(await screen.findByRole('button', { name: '+ Add provider' }))

    expect(await screen.findByText("You've added every provider we know.")).toBeInTheDocument()
    expect(screen.queryByRole('checkbox')).not.toBeInTheDocument()
  })

  it('closes the picker and explains when a provider was already added elsewhere', async () => {
    accountsServed(view(account('HSBC', 'MISSING')), view(account('HSBC', 'MISSING'), account('Monzo', 'MISSING')))
    server.use(
      // Another tab added Monzo, but this page has not seen it, so the picker still offers it.
      http.get('/api/providers', () =>
        HttpResponse.json([
          { id: 'hsbc', name: 'HSBC' },
          { id: 'monzo', name: 'Monzo' },
        ]),
      ),
      http.post('/api/accounts', () => problem(HttpStatus.CONFLICT, 'You already added Monzo. Nothing was added.')),
    )
    render(<ConnectAccountsPage />)

    await userEvent.click(await screen.findByRole('button', { name: '+ Add provider' }))
    await userEvent.click(await screen.findByLabelText('Monzo'))
    await userEvent.click(screen.getByRole('button', { name: 'Add 1' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('You already added Monzo. Nothing was added.')
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
    expect(await screen.findByRole('listitem', { name: 'Monzo' })).toBeInTheDocument()
  })

  it('becomes read-only once submitted', async () => {
    accountsServed({ submittedAt: '2026-12-05T10:00:00Z', accounts: [account('Barclays', 'UPLOADED', 'a.pdf')] })
    render(<ConnectAccountsPage />)

    expect(await screen.findByText(/Submitted on 5 Dec 2026/)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Submit' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Replace' })).not.toBeInTheDocument()
  })
})
