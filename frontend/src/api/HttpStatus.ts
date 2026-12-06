/** The HTTP status codes this app acts on, by name. */
export const HttpStatus = {
  OK: 200,
  BAD_REQUEST: 400,
  CONFLICT: 409,
  UNPROCESSABLE_CONTENT: 422,
  INTERNAL_SERVER_ERROR: 500,
  BAD_GATEWAY: 502,
  SERVICE_UNAVAILABLE: 503,
  GATEWAY_TIMEOUT: 504,
} as const

/** Statuses meaning the server could not be reached, e.g. the dev proxy cannot reach the backend. */
export const UNREACHABLE_STATUSES: number[] = [
  HttpStatus.BAD_GATEWAY,
  HttpStatus.SERVICE_UNAVAILABLE,
  HttpStatus.GATEWAY_TIMEOUT,
]

/** The server understood the request and refused it, so its view of the data is worth re-reading. */
export function isClientError(status: number): boolean {
  return status >= HttpStatus.BAD_REQUEST && status < HttpStatus.INTERNAL_SERVER_ERROR
}
