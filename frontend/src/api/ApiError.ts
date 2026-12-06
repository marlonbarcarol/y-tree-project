import type { Blocker } from './types'

/** Status of an ApiError raised when no HTTP response arrived at all. */
export const NO_RESPONSE = 0

/** A failed API call, built from the RFC 9457 problem detail the server returns. */
export class ApiError extends Error {
  readonly status: number
  readonly blockers: Blocker[]

  constructor(status: number, message: string, blockers: Blocker[] = []) {
    super(message)
    this.status = status
    this.blockers = blockers
  }
}
