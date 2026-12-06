import { http, HttpResponse } from 'msw'
import { describe, expect, it } from 'vitest'
import { server } from '../test/server'
import { ApiError, NO_RESPONSE } from './ApiError'
import { HttpClient } from './HttpClient'
import { HttpStatus } from './HttpStatus'

const UNREACHABLE = 'Could not reach the server. Check your connection and try again.'

const client = new HttpClient('/api/things')

describe('HttpClient', () => {
  it('sends the API version with every request, and returns the JSON answer', async () => {
    server.use(
      http.get('/api/things', ({ request }) => HttpResponse.json({ version: request.headers.get('API-Version') })),
    )

    expect(await client.get('')).toEqual({ version: '1' })
  })

  it('sends a body as JSON', async () => {
    server.use(
      http.put('/api/things/7', async ({ request }) =>
        HttpResponse.json({ contentType: request.headers.get('Content-Type'), body: await request.json() }),
      ),
    )

    expect(await client.put('/7', { fileName: 'hsbc.pdf' })).toEqual({
      contentType: 'application/json',
      body: { fileName: 'hsbc.pdf' },
    })
  })

  it('uses the method it is named after', async () => {
    server.use(
      http.post('/api/things', () => HttpResponse.json('posted')),
      http.delete('/api/things/7', () => HttpResponse.json('deleted')),
    )

    expect(await client.post('')).toBe('posted')
    expect(await client.delete('/7')).toBe('deleted')
  })

  it('turns a problem detail into an ApiError with its status, detail and blockers', async () => {
    const blockers = [{ reason: 'MISSING', accountId: 'hsbc', message: 'HSBC has no statement.' }]
    const problem = { status: HttpStatus.UNPROCESSABLE_CONTENT, detail: 'Not ready to submit.', blockers }
    server.use(http.post('/api/things/submit', () => HttpResponse.json(problem, { status: problem.status })))

    const failure = await client.post('/submit').catch((error: unknown) => error)

    expect(failure).toBeInstanceOf(ApiError)
    expect(failure).toMatchObject({ status: 422, message: 'Not ready to submit.', blockers })
  })

  it('has no blockers when the problem detail gives none', async () => {
    const problem = { status: HttpStatus.CONFLICT, detail: 'Already submitted.' }
    server.use(http.post('/api/things', () => HttpResponse.json(problem, { status: problem.status })))

    await expect(client.post('')).rejects.toMatchObject({ status: 409, message: 'Already submitted.', blockers: [] })
  })

  it('falls back to a general message when the error is not a problem detail', async () => {
    server.use(http.get('/api/things', () => new HttpResponse('<html>Oops</html>', { status: 500 })))

    await expect(client.get('')).rejects.toMatchObject({
      status: 500,
      message: 'Something went wrong. Please try again.',
    })
  })

  it('says the server could not be reached when no response arrives', async () => {
    server.use(http.get('/api/things', () => HttpResponse.error()))

    await expect(client.get('')).rejects.toMatchObject({ status: NO_RESPONSE, message: UNREACHABLE })
  })

  it('says the same when a proxy answers for an unreachable server', async () => {
    server.use(http.get('/api/things', () => new HttpResponse(null, { status: HttpStatus.GATEWAY_TIMEOUT })))

    await expect(client.get('')).rejects.toMatchObject({ status: 504, message: UNREACHABLE })
  })
})
