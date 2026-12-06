import { ApiError, NO_RESPONSE } from './ApiError'
import { UNREACHABLE_STATUSES } from './HttpStatus'

const API_VERSION = '1'
const UNREACHABLE = 'Could not reach the server. Check your connection and try again.'
const UNEXPECTED = 'Something went wrong. Please try again.'

/**
 * A thin wrapper around fetch. Every request carries the API version, and every failure, whether no
 * response or an error response, becomes an ApiError.
 */
export class HttpClient {
  private readonly baseUrl: string

  constructor(baseUrl: string) {
    this.baseUrl = baseUrl
  }

  get<T>(path: string): Promise<T> {
    return this.request('GET', path)
  }

  post<T>(path: string, body?: unknown): Promise<T> {
    return this.request('POST', path, body)
  }

  put<T>(path: string, body?: unknown): Promise<T> {
    return this.request('PUT', path, body)
  }

  delete<T>(path: string): Promise<T> {
    return this.request('DELETE', path)
  }

  private async request<T>(method: string, path: string, body?: unknown): Promise<T> {
    let response: Response
    try {
      response = await fetch(this.baseUrl + path, {
        method,
        headers: { 'API-Version': API_VERSION, ...(body ? { 'Content-Type': 'application/json' } : {}) },
        body: body ? JSON.stringify(body) : undefined,
      })
    } catch {
      throw new ApiError(NO_RESPONSE, UNREACHABLE)
    }
    if (UNREACHABLE_STATUSES.includes(response.status)) {
      throw new ApiError(response.status, UNREACHABLE)
    }
    if (!response.ok) {
      const problem = await response.json().catch(() => ({}))
      throw new ApiError(response.status, problem.detail ?? UNEXPECTED, problem.blockers)
    }
    return response.json()
  }
}
