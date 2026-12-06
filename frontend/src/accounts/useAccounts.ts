import { useEffect, useState } from 'react'
import { AccountsApi } from '../api/AccountsApi'
import { ApiError, NO_RESPONSE } from '../api/ApiError'
import { HttpStatus, isClientError } from '../api/HttpStatus'
import type { Account, AccountsView, Blocker, Statement } from '../api/types'

/** What the status line tells the client: what is happening, what succeeded or what failed. */
export type Notice = { kind: 'progress' | 'success' | 'error'; text: string }

/** Resolves to null when the action succeeded, or to the error the client should see. */
export type ActionResult = Promise<ApiError | null>

/**
 * Only invalid input (400) is worth fixing in the dialog it came from. Anything else (the provider
 * is already held, the account is gone, the accounts were submitted) can't be fixed there, so the
 * dialog closes and the status line explains.
 */
export function keepsDialogOpen(error: ApiError): boolean {
  return error.status === HttpStatus.BAD_REQUEST
}

/**
 * The client's accounts and every action on them. Each action shows progress, then replaces the
 * accounts with the server's answer, or shows why it failed.
 */
export function useAccounts() {
  const [view, setView] = useState<AccountsView | null>(null)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [pending, setPending] = useState(false)
  const [notice, setNotice] = useState<Notice | null>(null)
  const [blockers, setBlockers] = useState<Blocker[]>([])

  function readAccounts(): Promise<void> {
    return AccountsApi.list().then(setView)
  }

  function load() {
    readAccounts().catch((error: Error) => setLoadError(error.message))
  }

  useEffect(load, [])

  /**
   * @param fromDialog the action came from a dialog, which shows the error itself when it stays open
   */
  async function run(
    progress: string,
    action: () => Promise<AccountsView>,
    success: string,
    { fromDialog = false } = {},
  ): ActionResult {
    setPending(true)
    setNotice({ kind: 'progress', text: progress })
    try {
      setView(await action())
      setBlockers([])
      setNotice({ kind: 'success', text: success })
      return null
    } catch (error) {
      const apiError = error instanceof ApiError ? error : new ApiError(NO_RESPONSE, 'Something went wrong.')
      setBlockers(apiError.blockers)
      const shownInDialog = fromDialog && keepsDialogOpen(apiError)
      setNotice(shownInDialog ? null : { kind: 'error', text: apiError.message })
      // A refused change means our view may be stale (another tab, or midnight passed): re-read it
      // before the next action can start. If that fails too, keep what we have.
      if (isClientError(apiError.status)) await readAccounts().catch(() => {})
      return apiError
    } finally {
      setPending(false)
    }
  }

  return {
    view,
    loadError,
    notice,
    blockers,
    pending,

    retryLoad() {
      setLoadError(null)
      load()
    },

    add(providerIds: string[]): ActionResult {
      const plural = providerIds.length === 1 ? '' : 's'
      const success = `Added ${providerIds.length} provider${plural}.`
      return run('Adding providers…', () => AccountsApi.add(providerIds), success, { fromDialog: true })
    },

    remove(account: Account): ActionResult {
      const name = account.provider.name
      return run(`Removing ${name}…`, () => AccountsApi.remove(account.id), `Removed ${name}.`)
    },

    uploadStatement(account: Account, statement: Statement): ActionResult {
      const name = account.provider.name
      return run(
        `Uploading statement for ${name}…`,
        () => AccountsApi.uploadStatement(account.id, statement),
        `Statement for ${name} uploaded.`,
        { fromDialog: true },
      )
    },

    submit(): ActionResult {
      return run('Submitting…', AccountsApi.submit, 'Submitted. Your adviser now has everything they need.')
    },
  }
}
