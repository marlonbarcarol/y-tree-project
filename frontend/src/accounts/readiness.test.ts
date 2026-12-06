import { describe, expect, it } from 'vitest'
import { account } from '../test/fixtures'
import { filterByStatus, readinessOf } from './readiness'

describe('readinessOf', () => {
  it('counts Uploaded accounts as ready and the rest as needing attention', () => {
    const readiness = readinessOf([account('Barclays', 'UPLOADED', 'a.pdf'), account('HSBC', 'MISSING')])

    expect(readiness).toMatchObject({ ready: 1, total: 2, canSubmit: false })
    expect(readiness.needAttention.map((a) => a.provider.name)).toEqual(['HSBC'])
  })

  it('never allows submitting without any accounts', () => {
    expect(readinessOf([]).canSubmit).toBe(false)
  })
})

describe('filterByStatus', () => {
  it('keeps only accounts with the chosen status', () => {
    const accounts = [account('Barclays', 'UPLOADED', 'a.pdf'), account('Vanguard', 'OUTDATED', 'old.pdf')]

    expect(filterByStatus(accounts, 'OUTDATED').map((a) => a.provider.name)).toEqual(['Vanguard'])
    expect(filterByStatus(accounts, 'ALL')).toHaveLength(2)
  })
})
