import type { Account } from '../api/types'
import { formatDate } from '../lib/format'
import { Button } from '../ui/Button'
import { STATUS_LABEL } from './statusLabel'
import styles from './AccountRow.module.css'

interface Props {
  account: Account
  readOnly: boolean
  busy: boolean
  onUpload: () => void
  onRemove: () => void
}

export function AccountRow({ account, readOnly, busy, onUpload, onRemove }: Props) {
  const { provider, status, statement } = account

  function confirmRemove() {
    // Only ask when removing would throw away the client's work.
    if (statement && !window.confirm(`Remove ${provider.name}? Its statement will be discarded.`)) return
    onRemove()
  }

  return (
    <li className={styles.row} aria-label={provider.name}>
      <span className={styles.name}>{provider.name}</span>
      <span className={`${styles.status} ${styles[status]}`}>{STATUS_LABEL[status]}</span>
      <span className={styles.statement}>
        {statement && (
          <>
            <code>{statement.fileName}</code>
            <small>dated {formatDate(statement.statementDate)}</small>
          </>
        )}
      </span>
      {!readOnly && (
        <span className={styles.actions}>
          <Button disabled={busy} onClick={onUpload}>
            {statement ? 'Replace' : 'Upload'}
          </Button>
          <Button variant="icon" disabled={busy} aria-label={`Remove ${provider.name}`} onClick={confirmRemove}>
            ×
          </Button>
        </span>
      )}
    </li>
  )
}
