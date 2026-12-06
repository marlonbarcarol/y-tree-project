// Mirror the response and request records in backend/src/main/java/com/ytree/accountmanagement/model.

export type Status = 'MISSING' | 'UPLOADED' | 'OUTDATED'

export interface Provider {
  id: string
  name: string
}

export interface Statement {
  fileName: string
  statementDate: string // calendar date, e.g. 2026-11-05
}

export interface Account {
  id: string
  provider: Provider
  status: Status
  statement: Statement | null
}

export interface AccountsView {
  submittedAt: string | null
  accounts: Account[]
}

export interface Blocker {
  reason: 'MISSING' | 'OUTDATED' | 'NO_ACCOUNTS'
  accountId: string | null
  message: string
}
