import { formatTimestamp } from '../lib/format'
import styles from './SubmittedBanner.module.css'

export function SubmittedBanner({ submittedAt }: { submittedAt: string }) {
  return (
    <p className={styles.banner}>
      Submitted on {formatTimestamp(submittedAt)}. Thank you, your adviser now has everything they need.
    </p>
  )
}
