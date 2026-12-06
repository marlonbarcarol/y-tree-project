import type { Account, Status } from '../api/types'

export type StatusFilter = 'ALL' | Status

export interface Readiness {
  ready: number
  total: number
  /** Accounts that are Missing or Outdated. */
  needAttention: Account[]
  /** At least one account, and every one Uploaded. The server checks this again on submit. */
  canSubmit: boolean
}

/** Presentation only: the server works out each status, this just counts them. */
export function readinessOf(accounts: Account[]): Readiness {
  const needAttention = accounts.filter((account) => account.status !== 'UPLOADED')
  return {
    ready: accounts.length - needAttention.length,
    total: accounts.length,
    needAttention,
    canSubmit: accounts.length > 0 && needAttention.length === 0,
  }
}

export function filterByStatus(accounts: Account[], filter: StatusFilter): Account[] {
  return filter === 'ALL' ? accounts : accounts.filter((account) => account.status === filter)
}
