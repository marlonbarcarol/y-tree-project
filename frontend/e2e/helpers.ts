import { expect, type Page } from '@playwright/test'
import { todayInUtc } from '../src/lib/format'

/** Opens the upload dialog on a provider's row and uploads a statement, dated today by default. */
export async function uploadStatement(
  page: Page,
  provider: string,
  button: 'Upload' | 'Replace',
  statementDate = todayInUtc(),
) {
  await page.getByRole('listitem', { name: provider }).getByRole('button', { name: button }).click()
  const dialog = page.getByRole('dialog', { name: `Upload a statement for ${provider}` })
  await dialog.getByLabel('Statement file name').fill(`${provider.toLowerCase()}.pdf`)
  await dialog.getByLabel('Date on the statement').fill(statementDate)
  await dialog.getByRole('button', { name: 'Upload' }).click()
  await expect(page.getByRole('status')).toHaveText(`Statement for ${provider} uploaded.`)
}

/** The UTC date some calendar months ago, as YYYY-MM-DD. */
export function monthsAgo(months: number): string {
  const date = new Date(`${todayInUtc()}T00:00:00Z`)
  date.setUTCMonth(date.getUTCMonth() - months)
  return date.toISOString().slice(0, 10)
}
