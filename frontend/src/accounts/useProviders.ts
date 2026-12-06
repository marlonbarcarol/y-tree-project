import { useEffect, useState } from 'react'
import { ProvidersApi } from '../api/ProvidersApi'
import type { Provider } from '../api/types'

/** The whole catalogue, held or not. Null while loading. */
export function useProviders() {
  const [providers, setProviders] = useState<Provider[] | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    ProvidersApi.list().then(setProviders, (failure: Error) => setError(failure.message))
  }, [])

  return { providers, error }
}
