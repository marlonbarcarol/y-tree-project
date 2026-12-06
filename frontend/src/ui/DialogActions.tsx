import text from './text.module.css'
import { Button } from './Button'
import styles from './DialogActions.module.css'

interface Props {
  confirmLabel: string
  confirmDisabled?: boolean
  /** Why the last confirm failed, shown above the buttons. */
  error?: string | null
  onCancel: () => void
}

/** The error, if any, then Cancel and confirm buttons at the bottom of a dialog's form. */
export function DialogActions({ confirmLabel, confirmDisabled, error, onCancel }: Props) {
  return (
    <>
      {error && (
        <p role="alert" className={text.error}>
          {error}
        </p>
      )}
      <div className={styles.actions}>
        <Button onClick={onCancel}>Cancel</Button>
        <Button type="submit" variant="primary" disabled={confirmDisabled}>
          {confirmLabel}
        </Button>
      </div>
    </>
  )
}
