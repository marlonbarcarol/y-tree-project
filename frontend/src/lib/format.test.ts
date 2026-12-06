import { afterEach, describe, expect, it, vi } from 'vitest'
import { formatDate, formatTimestamp, todayInUtc } from './format'

afterEach(() => {
  vi.unstubAllEnvs()
  vi.useRealTimers()
})

describe('formatDate', () => {
  it('shows the date printed on the statement, even west of the UK', () => {
    vi.stubEnv('TZ', 'America/New_York') // midnight UTC is still the previous day here

    expect(formatDate('2026-11-05')).toBe('5 Nov 2026')
  })
})

describe('formatTimestamp', () => {
  it('shows the UTC date of the moment, even where it is already the next day', () => {
    vi.stubEnv('TZ', 'Asia/Tokyo') // 23:30 UTC is 08:30 the next morning here

    expect(formatTimestamp('2026-07-05T23:30:00Z')).toBe('5 Jul 2026')
  })
})

describe('todayInUtc', () => {
  it('is the UTC date, which the server checks statement dates against', () => {
    vi.stubEnv('TZ', 'Europe/London') // 00:30 on 6 Jul in London (BST)
    vi.useFakeTimers({ now: new Date('2026-07-05T23:30:00Z') })

    expect(todayInUtc()).toBe('2026-07-05')
  })
})
