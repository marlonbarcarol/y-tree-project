import type { Blocker } from '../api/types'
import text from '../ui/text.module.css'
import type { Notice } from './useAccounts'

const STYLE_BY_KIND: Record<Notice['kind'], string> = {
  progress: text.muted,
  success: text.success,
  error: text.error,
}

/**
 * What is happening and what succeeded, announced politely. What failed, and why, is announced
 * straight away as an alert.
 */
export function StatusLine({ notice, blockers }: { notice: Notice | null; blockers: Blocker[] }) {
  const isError = notice?.kind === 'error'
  return (
    <div
      role={isError ? 'alert' : 'status'}
      aria-live={isError ? 'assertive' : 'polite'}
      className={notice ? STYLE_BY_KIND[notice.kind] : undefined}
    >
      {notice?.text}
      {blockers.length > 0 && (
        <ul>
          {blockers.map((blocker) => (
            <li key={blocker.accountId ?? blocker.reason}>{blocker.message}</li>
          ))}
        </ul>
      )}
    </div>
  )
}
