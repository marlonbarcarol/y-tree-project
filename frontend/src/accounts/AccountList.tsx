import type { Account } from '../api/types'
import { AccountRow } from './AccountRow'
import styles from './AccountList.module.css'

interface Props {
  /** The accounts to show, already filtered. */
  accounts: Account[]
  hasAnyAccount: boolean
  readOnly: boolean
  busy: boolean
  onUpload: (account: Account) => void
  onRemove: (account: Account) => void
}

export function AccountList({ accounts, hasAnyAccount, readOnly, busy, onUpload, onRemove }: Props) {
  return (
    <ul className={styles.list} aria-label="Your accounts">
      {accounts.map((account) => (
        <AccountRow
          key={account.id}
          account={account}
          readOnly={readOnly}
          busy={busy}
          onUpload={() => onUpload(account)}
          onRemove={() => onRemove(account)}
        />
      ))}
      {hasAnyAccount && accounts.length === 0 && <li className={styles.empty}>No accounts with this status.</li>}
    </ul>
  )
}
