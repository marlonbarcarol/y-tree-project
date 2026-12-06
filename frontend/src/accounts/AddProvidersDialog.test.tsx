import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError, NO_RESPONSE } from '../api/ApiError'
import { HttpStatus } from '../api/HttpStatus'
import { ProvidersApi } from '../api/ProvidersApi'
import type { Account, Provider } from '../api/types'
import { account } from '../test/fixtures'
import { AddProvidersDialog } from './AddProvidersDialog'

const CATALOGUE: Provider[] = [
  { id: 'aviva', name: 'Aviva' },
  { id: 'barclays', name: 'Barclays' },
  { id: 'monzo', name: 'Monzo' },
]

function renderDialog({ accounts = [] as Account[], onAdd = vi.fn().mockResolvedValue(null) } = {}) {
  const onClose = vi.fn()
  render(<AddProvidersDialog accounts={accounts} onAdd={onAdd} onClose={onClose} />)
  return { onAdd, onClose }
}

function offered(): (string | null)[] {
  return screen.getAllByRole('checkbox').map((checkbox) => checkbox.closest('label')!.textContent)
}

afterEach(() => {
  vi.restoreAllMocks()
})

describe('AddProvidersDialog', () => {
  it('says it is loading until the catalogue arrives', async () => {
    vi.spyOn(ProvidersApi, 'list').mockResolvedValue(CATALOGUE)
    renderDialog()

    expect(screen.getByText('Loading providers…')).toBeInTheDocument()
    expect(await screen.findByRole('checkbox', { name: 'Aviva' })).toBeInTheDocument()
    expect(screen.queryByText('Loading providers…')).not.toBeInTheDocument()
  })

  it('leaves out the providers the client already holds', async () => {
    vi.spyOn(ProvidersApi, 'list').mockResolvedValue(CATALOGUE)
    renderDialog({ accounts: [account('Barclays', 'MISSING')] })

    await screen.findByRole('checkbox', { name: 'Aviva' })
    expect(offered()).toEqual(['Aviva', 'Monzo'])
  })

  it('says so when the client holds every provider', async () => {
    vi.spyOn(ProvidersApi, 'list').mockResolvedValue([{ id: 'barclays', name: 'Barclays' }])
    renderDialog({ accounts: [account('Barclays', 'MISSING')] })

    expect(await screen.findByText("You've added every provider we know.")).toBeInTheDocument()
  })

  it('narrows the list as the client searches, whatever the case', async () => {
    vi.spyOn(ProvidersApi, 'list').mockResolvedValue(CATALOGUE)
    renderDialog()
    await screen.findByRole('checkbox', { name: 'Aviva' })

    await userEvent.type(screen.getByRole('searchbox', { name: 'Search providers' }), ' MON ')

    expect(offered()).toEqual(['Monzo'])
  })

  it('says so when no provider matches the search', async () => {
    vi.spyOn(ProvidersApi, 'list').mockResolvedValue(CATALOGUE)
    renderDialog()
    await screen.findByRole('checkbox', { name: 'Aviva' })

    await userEvent.type(screen.getByRole('searchbox', { name: 'Search providers' }), 'zzz')

    expect(screen.getByText('No providers match.')).toBeInTheDocument()
    expect(screen.queryByRole('checkbox')).not.toBeInTheDocument()
  })

  it('keeps Add disabled until a provider is ticked, and again once it is unticked', async () => {
    vi.spyOn(ProvidersApi, 'list').mockResolvedValue(CATALOGUE)
    renderDialog()
    const monzo = await screen.findByRole('checkbox', { name: 'Monzo' })
    expect(screen.getByRole('button', { name: 'Add' })).toBeDisabled()

    await userEvent.click(monzo)
    expect(screen.getByRole('button', { name: 'Add 1' })).toBeEnabled()

    await userEvent.click(monzo)
    expect(screen.getByRole('button', { name: 'Add' })).toBeDisabled()
  })

  it('adds every ticked provider at once, including one the search now hides', async () => {
    vi.spyOn(ProvidersApi, 'list').mockResolvedValue(CATALOGUE)
    const { onAdd } = renderDialog()

    await userEvent.click(await screen.findByRole('checkbox', { name: 'Monzo' }))
    await userEvent.type(screen.getByRole('searchbox', { name: 'Search providers' }), 'avi')
    await userEvent.click(screen.getByRole('checkbox', { name: 'Aviva' }))
    await userEvent.click(screen.getByRole('button', { name: 'Add 2' }))

    expect(onAdd).toHaveBeenCalledWith(['monzo', 'aviva'])
  })

  it('shows why the server refused to add', async () => {
    vi.spyOn(ProvidersApi, 'list').mockResolvedValue(CATALOGUE)
    const refusal = new ApiError(HttpStatus.BAD_REQUEST, 'Unknown provider: monzo.')
    renderDialog({ onAdd: vi.fn().mockResolvedValue(refusal) })

    await userEvent.click(await screen.findByRole('checkbox', { name: 'Monzo' }))
    await userEvent.click(screen.getByRole('button', { name: 'Add 1' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Unknown provider: monzo.')
  })

  it('shows why the catalogue could not be loaded', async () => {
    vi.spyOn(ProvidersApi, 'list').mockRejectedValue(new ApiError(NO_RESPONSE, 'Could not reach the server.'))
    renderDialog()

    expect(await screen.findByRole('alert')).toHaveTextContent('Could not reach the server.')
    expect(screen.queryByText('Loading providers…')).not.toBeInTheDocument()
  })

  it('closes on Cancel without adding', async () => {
    vi.spyOn(ProvidersApi, 'list').mockResolvedValue(CATALOGUE)
    const { onAdd, onClose } = renderDialog()
    await screen.findByRole('checkbox', { name: 'Aviva' })

    await userEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(onClose).toHaveBeenCalledOnce()
    expect(onAdd).not.toHaveBeenCalled()
  })
})
