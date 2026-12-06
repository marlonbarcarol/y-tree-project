import { useState } from 'react'
import type { ApiError } from '../api/ApiError'
import type { Account, Statement } from '../api/types'
import { todayInUtc } from '../lib/format'
import { STATEMENT_MAX_AGE_MONTHS } from '../lib/statementRules'
import { DialogActions } from '../ui/DialogActions'
import { Modal } from '../ui/Modal'
import text from '../ui/text.module.css'
import { useConfirmAction } from '../ui/useConfirmAction'
import styles from './UploadDialog.module.css'

interface Props {
  account: Account
  /** Resolves to null once uploaded, or to the reason it was refused. */
  onUpload: (statement: Statement) => Promise<ApiError | null>
  onClose: () => void
}

/** The client types the file name and the date printed on the statement: no real file handling. */
export function UploadDialog({ account, onUpload, onClose }: Props) {
  const [fileName, setFileName] = useState('')
  const [statementDate, setStatementDate] = useState('')
  const upload = useConfirmAction(onUpload)

  return (
    <Modal title={`Upload a statement for ${account.provider.name}`} onClose={onClose}>
      <form
        onSubmit={(event) => {
          event.preventDefault()
          upload.confirm({ fileName: fileName.trim(), statementDate })
        }}
      >
        <label className={styles.field}>
          Statement file name
          <input
            type="text"
            required
            placeholder="statement.pdf"
            value={fileName}
            onChange={(event) => setFileName(event.target.value)}
          />
        </label>
        <label className={styles.field}>
          Date on the statement
          <input
            type="date"
            required
            max={todayInUtc()}
            value={statementDate}
            onChange={(event) => setStatementDate(event.target.value)}
          />
        </label>
        <p className={text.muted}>It must be dated within the last {STATEMENT_MAX_AGE_MONTHS} months to count.</p>
        <DialogActions
          confirmLabel={upload.submitting ? 'Uploading…' : 'Upload'}
          confirmDisabled={upload.submitting}
          error={upload.error}
          onCancel={onClose}
        />
      </form>
    </Modal>
  )
}
