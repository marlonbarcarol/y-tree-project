import { useState } from 'react'
import type { Account } from '../api/types'
import { Button } from '../ui/Button'
import { Card } from '../ui/Card'
import text from '../ui/text.module.css'
import { AccountList } from './AccountList'
import { AddProvidersDialog } from './AddProvidersDialog'
import { filterByStatus, readinessOf, type StatusFilter } from './readiness'
import { StatusFilterSelect } from './StatusFilterSelect'
import { StatusLine } from './StatusLine'
import { SubmitBar } from './SubmitBar'
import { SubmittedBanner } from './SubmittedBanner'
import { UploadDialog } from './UploadDialog'
import { keepsDialogOpen, useAccounts } from './useAccounts'

const TITLE = 'Connect your accounts'

/** The whole screen: it answers "am I ready to submit?" */
export function ConnectAccountsPage() {
  const { view, loadError, notice, blockers, pending, retryLoad, ...actions } = useAccounts()
  const [filter, setFilter] = useState<StatusFilter>('ALL')
  const [adding, setAdding] = useState(false)
  const [uploadingFor, setUploadingFor] = useState<Account | null>(null)

  if (loadError) {
    return (
      <Card title={TITLE}>
        <p role="alert" className={text.error}>
          {loadError}
        </p>
        <Button onClick={retryLoad}>Try again</Button>
      </Card>
    )
  }
  if (!view) {
    return (
      <Card title={TITLE}>
        <p className={text.muted}>Loading your accounts…</p>
      </Card>
    )
  }

  const { submittedAt, accounts } = view
  const readOnly = submittedAt !== null
  const readiness = readinessOf(accounts)

  return (
    <Card title={TITLE} aside={`${readiness.ready} of ${readiness.total} ready`}>
      {submittedAt && <SubmittedBanner submittedAt={submittedAt} />}

      <StatusFilterSelect value={filter} onChange={setFilter} />

      <AccountList
        accounts={filterByStatus(accounts, filter)}
        hasAnyAccount={accounts.length > 0}
        readOnly={readOnly}
        busy={pending}
        onUpload={setUploadingFor}
        onRemove={actions.remove}
      />

      {!readOnly && (
        <SubmitBar
          readiness={readiness}
          busy={pending}
          onAddProviders={() => setAdding(true)}
          onSubmit={actions.submit}
        />
      )}

      <StatusLine notice={notice} blockers={blockers} />

      {adding && (
        <AddProvidersDialog
          accounts={accounts}
          onClose={() => setAdding(false)}
          onAdd={async (providerIds) => {
            const failure = await actions.add(providerIds)
            if (!failure || !keepsDialogOpen(failure)) setAdding(false)
            return failure
          }}
        />
      )}
      {uploadingFor && (
        <UploadDialog
          account={uploadingFor}
          onClose={() => setUploadingFor(null)}
          onUpload={async (statement) => {
            const failure = await actions.uploadStatement(uploadingFor, statement)
            if (!failure || !keepsDialogOpen(failure)) setUploadingFor(null)
            return failure
          }}
        />
      )}
    </Card>
  )
}
