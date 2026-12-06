import { expect, test, type Page } from '@playwright/test'
import { HttpStatus } from '../src/api/HttpStatus'
import type { AccountsView } from '../src/api/types'
import { todayInUtc } from '../src/lib/format'
import { uploadStatement } from './helpers'

/** A tiny stateful stand-in for the backend, so the screen can be exercised without Java. */
async function stubApi(page: Page) {
  const catalogue = ['Barclays', 'HSBC', 'Monzo', 'Nationwide'].map((name) => ({ id: name.toLowerCase(), name }))
  const state: AccountsView = {
    submittedAt: null,
    accounts: [
      {
        id: 'a1',
        provider: catalogue[0],
        status: 'UPLOADED',
        statement: { fileName: 'jan.pdf', statementDate: todayInUtc() },
      },
      { id: 'a2', provider: catalogue[1], status: 'MISSING', statement: null },
    ],
  }
  const json = (body: unknown, status: number = HttpStatus.OK) => ({
    status,
    contentType: 'application/json',
    body: JSON.stringify(body),
  })

  await page.route('**/api/providers', (route) => route.fulfill(json(catalogue)))
  await page.route('**/api/accounts', (route) => {
    if (route.request().method() === 'POST') {
      for (const id of route.request().postDataJSON().providerIds as string[]) {
        state.accounts.push({ id, provider: catalogue.find((p) => p.id === id)!, status: 'MISSING', statement: null })
      }
    }
    return route.fulfill(json(state))
  })
  await page.route('**/api/accounts/*/statement', (route) => {
    const id = route.request().url().split('/').at(-2)
    const account = state.accounts.find((a) => a.id === id)!
    account.statement = route.request().postDataJSON()
    account.status = 'UPLOADED'
    return route.fulfill(json(state))
  })
  await page.route('**/api/accounts/submit', (route) => {
    state.submittedAt = new Date().toISOString()
    return route.fulfill(json(state))
  })
}

test.beforeEach(async ({ page }) => {
  await stubApi(page)
  await page.goto('/')
})

test('the picker hides providers already added and adds several at once', async ({ page }) => {
  await page.getByRole('button', { name: '+ Add provider' }).click()
  const dialog = page.getByRole('dialog', { name: 'Add providers' })

  await expect(dialog.getByRole('checkbox')).toHaveCount(2)
  await expect(dialog.getByLabel('HSBC')).toHaveCount(0)

  await dialog.getByLabel('Monzo').check()
  await dialog.getByLabel('Nationwide').check()
  await dialog.getByRole('button', { name: 'Add 2' }).click()

  await expect(page.getByRole('status')).toHaveText('Added 2 providers.')
  await expect(page.getByText('1 of 4 ready')).toBeVisible()
})

test('uploading the missing statement enables Submit, and submitting makes the screen read-only', async ({ page }) => {
  await expect(page.getByText('1 of 2 ready')).toBeVisible()
  await expect(page.getByRole('button', { name: 'Submit' })).toBeDisabled()

  await uploadStatement(page, 'HSBC', 'Upload')

  await expect(page.getByText('2 of 2 ready')).toBeVisible()
  await page.getByRole('button', { name: 'Submit' }).click()
  await expect(page.getByText(/^Submitted on/)).toBeVisible()
  await expect(page.getByRole('button', { name: 'Replace' })).toHaveCount(0)
})
