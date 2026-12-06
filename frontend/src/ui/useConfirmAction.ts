import { useState } from 'react'

/**
 * Runs a dialog's confirm action, tracking whether it is in flight and the error to show. The
 * caller decides whether the dialog stays open after a failure.
 */
export function useConfirmAction<T>(action: (value: T) => Promise<Error | null>) {
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState<string | null>(null)

  async function confirm(value: T) {
    setSubmitting(true)
    setError(null)
    const failure = await action(value)
    setSubmitting(false)
    if (failure) setError(failure.message)
  }

  return { submitting, error, confirm }
}
