import { HttpClient } from './HttpClient'
import type { AccountsView, Statement } from './types'

/** The client's accounts. Every call returns the whole, updated list. */
export class AccountsApi {
  private static readonly api = new HttpClient('/api/accounts')

  static list(): Promise<AccountsView> {
    return AccountsApi.api.get('')
  }

  static add(providerIds: string[]): Promise<AccountsView> {
    return AccountsApi.api.post('', { providerIds })
  }

  static remove(accountId: string): Promise<AccountsView> {
    return AccountsApi.api.delete(`/${accountId}`)
  }

  static uploadStatement(accountId: string, statement: Statement): Promise<AccountsView> {
    return AccountsApi.api.put(`/${accountId}/statement`, statement)
  }

  static submit(): Promise<AccountsView> {
    return AccountsApi.api.post('/submit')
  }
}
