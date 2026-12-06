import { HttpClient } from './HttpClient'
import type { Provider } from './types'

/** The catalogue of Providers. */
export class ProvidersApi {
  private static readonly api = new HttpClient('/api/providers')

  /** Every provider in alphabetical order, including the ones the client holds. */
  static list(): Promise<Provider[]> {
    return ProvidersApi.api.get('')
  }
}
