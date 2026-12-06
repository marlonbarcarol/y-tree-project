import { expect, test, type Page } from '@playwright/test'
import { monthsAgo, uploadStatement } from './helpers'

// Against the real Spring Boot app, started fresh by Playwright with its seed client: Barclays and
// Fidelity Uploaded, HSBC Missing, Vanguard Outdated.
//
// The app has one client, and a submission can't be undone, so these tests are one client's
// onboarding in order, each starting where the previous one left off, and submitting comes last.
// So never add retries (a retry would rerun the group against a changed backend), and keep these
// tests in this one file (another e2e file would run in parallel against the same client).
test.describe.configure({ mode: 'serial' })

function row(page: Page, provider: string) {
  return page.getByRole('listitem', { name: provider })
}

test.beforeEach(async ({ page }) => {
  await page.goto('/')
})

test('shows what the server says about each account, and filters by status', async ({ page }) => {
  await expect(page.getByText('2 of 4 ready')).toBeVisible()
  await expect(row(page, 'HSBC').getByText('Missing', { exact: true })).toBeVisible()
  await expect(row(page, 'Vanguard').getByText('Outdated', { exact: true })).toBeVisible()
  await expect(page.getByRole('button', { name: 'Submit' })).toBeDisabled()
  await expect(page.getByText(/Before you can submit: HSBC \(missing\), Vanguard \(outdated\)/)).toBeVisible()

  await page.getByLabel('Filter').selectOption({ label: 'Outdated' })
  await expect(page.getByRole('listitem')).toHaveCount(1)
  await expect(row(page, 'Vanguard')).toBeVisible()
})

test('adds providers through the picker, which then stops offering them', async ({ page }) => {
  await page.getByRole('button', { name: '+ Add provider' }).click()
  const picker = page.getByRole('dialog', { name: 'Add providers' })
  // Wait for the list (14 in the catalogue, 4 held), or the next line would pass while loading.
  await expect(picker.getByRole('checkbox')).toHaveCount(10)
  await expect(picker.getByLabel('Barclays')).toHaveCount(0)

  await picker.getByRole('searchbox', { name: 'Search providers' }).fill('mon')
  await picker.getByLabel('Monzo').check()
  await picker.getByRole('searchbox', { name: 'Search providers' }).fill('nation')
  await picker.getByLabel('Nationwide').check()
  await picker.getByRole('button', { name: 'Add 2' }).click()

  await expect(page.getByRole('status')).toHaveText('Added 2 providers.')
  await expect(row(page, 'Monzo').getByText('Missing', { exact: true })).toBeVisible()
  await expect(page.getByText('2 of 6 ready')).toBeVisible()

  await page.getByRole('button', { name: '+ Add provider' }).click()
  await expect(picker.getByRole('checkbox')).toHaveCount(8)
  await expect(picker.getByLabel('Monzo')).toHaveCount(0)
  await picker.getByRole('button', { name: 'Cancel' }).click()
})

test('an old statement is accepted but does not count until replaced', async ({ page }) => {
  await uploadStatement(page, 'Monzo', 'Upload', monthsAgo(4))
  await expect(row(page, 'Monzo').getByText('Outdated', { exact: true })).toBeVisible()
  await expect(page.getByText('2 of 6 ready')).toBeVisible()

  await uploadStatement(page, 'Monzo', 'Replace')
  await expect(row(page, 'Monzo').getByText('Uploaded', { exact: true })).toBeVisible()
  await expect(page.getByText('3 of 6 ready')).toBeVisible()
})

test('removing an account asks first only when it would discard a statement', async ({ page }) => {
  await row(page, 'Nationwide').getByRole('button', { name: 'Remove Nationwide' }).click()
  await expect(page.getByRole('status')).toHaveText('Removed Nationwide.')
  await expect(row(page, 'Nationwide')).toHaveCount(0)

  page.once('dialog', (dialog) => dialog.dismiss())
  await row(page, 'Fidelity').getByRole('button', { name: 'Remove Fidelity' }).click()
  await expect(row(page, 'Fidelity')).toBeVisible()

  page.once('dialog', (dialog) => dialog.accept())
  await row(page, 'Fidelity').getByRole('button', { name: 'Remove Fidelity' }).click()
  await expect(page.getByRole('status')).toHaveText('Removed Fidelity.')
  await expect(page.getByText('2 of 4 ready')).toBeVisible()
})

test('submits once every statement is current, and a reload stays read-only', async ({ page, context }) => {
  // A second tab, opened before submitting, still offers changes.
  const staleTab = await context.newPage()
  await staleTab.goto('/')
  await expect(staleTab.getByRole('button', { name: 'Submit' })).toBeVisible()

  await uploadStatement(page, 'HSBC', 'Upload')
  await uploadStatement(page, 'Vanguard', 'Replace')
  await expect(page.getByText('4 of 4 ready')).toBeVisible()
  await page.getByRole('button', { name: 'Submit' }).click()
  await expect(page.getByText(/^Submitted on/)).toBeVisible()

  await page.reload()
  await expect(page.getByText(/^Submitted on/)).toBeVisible()
  await expect(page.getByRole('button', { name: 'Submit' })).toHaveCount(0)

  // The server refuses the stale tab's change, and the tab catches up.
  staleTab.once('dialog', (dialog) => dialog.accept())
  await row(staleTab, 'Barclays').getByRole('button', { name: 'Remove Barclays' }).click()
  await expect(staleTab.getByRole('alert')).toHaveText(
    'Your accounts have already been submitted and can no longer change.',
  )
  await expect(staleTab.getByText(/^Submitted on/)).toBeVisible()
})
