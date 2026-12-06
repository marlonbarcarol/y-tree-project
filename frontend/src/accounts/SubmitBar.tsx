import { STATEMENT_MAX_AGE_MONTHS } from '../lib/statementRules'
import { Button } from '../ui/Button'
import text from '../ui/text.module.css'
import type { Readiness } from './readiness'
import { STATUS_LABEL } from './statusLabel'
import styles from './SubmitBar.module.css'

interface Props {
  readiness: Readiness
  busy: boolean
  onAddProviders: () => void
  onSubmit: () => void
}

/** Add providers, submit, and what still stands in the way of submitting. */
export function SubmitBar({ readiness, busy, onAddProviders, onSubmit }: Props) {
  return (
    <>
      <footer className={styles.bar}>
        <Button variant="dashed" disabled={busy} onClick={onAddProviders}>
          + Add provider
        </Button>
        <Button variant="primary" disabled={!readiness.canSubmit || busy} onClick={onSubmit}>
          Submit
        </Button>
      </footer>
      <WhatIsInTheWay readiness={readiness} />
    </>
  )
}

function WhatIsInTheWay({ readiness }: { readiness: Readiness }) {
  if (readiness.total === 0) {
    return <p className={text.muted}>Add the providers you hold money with before you can submit.</p>
  }
  if (readiness.needAttention.length === 0) return null

  const outstanding = readiness.needAttention
    .map((account) => `${account.provider.name} (${STATUS_LABEL[account.status].toLowerCase()})`)
    .join(', ')
  return (
    <p className={text.muted}>
      Before you can submit: {outstanding}. Statements must be dated within the last {STATEMENT_MAX_AGE_MONTHS} months.
    </p>
  )
}
