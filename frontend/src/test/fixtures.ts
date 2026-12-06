import type { Account, AccountsView } from '../api/types'

export function account(name: string, status: Account['status'], fileName?: string): Account {
  return {
    id: name.toLowerCase(),
    provider: { id: name.toLowerCase(), name },
    status,
    statement: fileName ? { fileName, statementDate: '2026-11-05' } : null,
  }
}

export function view(...accounts: Account[]): AccountsView {
  return { submittedAt: null, accounts }
}
