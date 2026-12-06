import { act, renderHook, waitFor } from '@testing-library/react'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AccountsApi } from '../api/AccountsApi'
import { ApiError, NO_RESPONSE } from '../api/ApiError'
import { HttpStatus } from '../api/HttpStatus'
import type { AccountsView, Blocker } from '../api/types'
import { account, view } from '../test/fixtures'
import { keepsDialogOpen, useAccounts } from './useAccounts'

const hsbc = account('HSBC', 'MISSING')

/** Renders the hook and waits for the first load of these accounts. */
async function loaded(accounts: AccountsView) {
  const list = vi.spyOn(AccountsApi, 'list').mockResolvedValue(accounts)
  const { result } = renderHook(() => useAccounts())
  await waitFor(() => expect(result.current.view).toEqual(accounts))
  return { result, list }
}

afterEach(() => {
  vi.restoreAllMocks()
})

describe('useAccounts', () => {
  it('loads the accounts', async () => {
    const { result } = await loaded(view(hsbc))

    expect(result.current.view).toEqual(view(hsbc))
    expect(result.current.loadError).toBeNull()
    expect(result.current.pending).toBe(false)
  })

  it('reports a failed load, and loads again when asked', async () => {
    vi.spyOn(AccountsApi, 'list')
      .mockRejectedValueOnce(new ApiError(NO_RESPONSE, 'Could not reach the server.'))
      .mockResolvedValue(view(hsbc))
    const { result } = renderHook(() => useAccounts())
    await waitFor(() => expect(result.current.loadError).toBe('Could not reach the server.'))

    act(() => result.current.retryLoad())

    await waitFor(() => expect(result.current.view).toEqual(view(hsbc)))
    expect(result.current.loadError).toBeNull()
  })

  it('replaces the accounts with the server’s answer and says what succeeded', async () => {
    const { result } = await loaded(view())
    const withMonzo = view(account('Monzo', 'MISSING'))
    const add = vi.spyOn(AccountsApi, 'add').mockResolvedValue(withMonzo)

    const failure = await act(() => result.current.add(['monzo']))

    expect(failure).toBeNull()
    expect(add).toHaveBeenCalledWith(['monzo'])
    expect(result.current.view).toEqual(withMonzo)
    expect(result.current.notice).toEqual({ kind: 'success', text: 'Added 1 provider.' })
  })

  it('is pending and says what is happening while a change is in flight', async () => {
    const { result } = await loaded(view(hsbc))
    let answer!: (accounts: AccountsView) => void
    vi.spyOn(AccountsApi, 'remove').mockReturnValue(new Promise((resolve) => (answer = resolve)))

    act(() => {
      result.current.remove(hsbc)
    })
    expect(result.current.pending).toBe(true)
    expect(result.current.notice).toEqual({ kind: 'progress', text: 'Removing HSBC…' })

    await act(async () => answer(view()))
    expect(result.current.pending).toBe(false)
    expect(result.current.notice).toEqual({ kind: 'success', text: 'Removed HSBC.' })
  })

  it('shows the reason and the blockers when a submit is rejected', async () => {
    const { result } = await loaded(view(hsbc))
    const blockers: Blocker[] = [{ reason: 'MISSING', accountId: 'hsbc', message: 'HSBC has no statement.' }]
    const rejection = new ApiError(HttpStatus.UNPROCESSABLE_CONTENT, 'Some accounts still need a statement.', blockers)
    vi.spyOn(AccountsApi, 'submit').mockRejectedValue(rejection)

    const failure = await act(() => result.current.submit())

    expect(failure).toBe(rejection)
    expect(result.current.notice).toEqual({ kind: 'error', text: 'Some accounts still need a statement.' })
    expect(result.current.blockers).toEqual(blockers)
    expect(result.current.pending).toBe(false)
  })

  it('reads the accounts again after a refused change, as the screen may be out of date', async () => {
    const { result, list } = await loaded(view(hsbc))
    const submitted = { submittedAt: '2026-12-05T10:00:00Z', accounts: [account('HSBC', 'UPLOADED', 'a.pdf')] }
    list.mockResolvedValue(submitted)
    vi.spyOn(AccountsApi, 'remove').mockRejectedValue(new ApiError(HttpStatus.CONFLICT, 'Already submitted.'))

    await act(() => result.current.remove(hsbc))

    expect(result.current.view).toEqual(submitted)
    expect(result.current.notice).toEqual({ kind: 'error', text: 'Already submitted.' })
  })

  it('leaves invalid input to the dialog it came from', async () => {
    const { result } = await loaded(view(hsbc))
    const invalid = new ApiError(HttpStatus.BAD_REQUEST, 'The statement date cannot be in the future.')
    vi.spyOn(AccountsApi, 'uploadStatement').mockRejectedValue(invalid)

    const failure = await act(() =>
      result.current.uploadStatement(hsbc, { fileName: 'hsbc.pdf', statementDate: '2026-12-01' }),
    )

    expect(failure).toBe(invalid)
    expect(result.current.notice).toBeNull()
  })

  it('clears the old blockers once a change succeeds', async () => {
    const { result } = await loaded(view(hsbc))
    const blockers: Blocker[] = [{ reason: 'MISSING', accountId: 'hsbc', message: 'HSBC has no statement.' }]
    vi.spyOn(AccountsApi, 'submit').mockRejectedValue(new ApiError(HttpStatus.UNPROCESSABLE_CONTENT, 'No.', blockers))
    vi.spyOn(AccountsApi, 'uploadStatement').mockResolvedValue(view(account('HSBC', 'UPLOADED', 'hsbc.pdf')))
    await act(() => result.current.submit())

    await act(() => result.current.uploadStatement(hsbc, { fileName: 'hsbc.pdf', statementDate: '2026-12-01' }))

    expect(result.current.blockers).toEqual([])
    expect(result.current.notice).toEqual({ kind: 'success', text: 'Statement for HSBC uploaded.' })
  })
})

describe('keepsDialogOpen', () => {
  it('is true only for invalid input, which the client can fix in the dialog', () => {
    expect(keepsDialogOpen(new ApiError(HttpStatus.BAD_REQUEST, 'Invalid.'))).toBe(true)
    expect(keepsDialogOpen(new ApiError(HttpStatus.CONFLICT, 'Already held.'))).toBe(false)
    expect(keepsDialogOpen(new ApiError(NO_RESPONSE, 'Unreachable.'))).toBe(false)
  })
})
