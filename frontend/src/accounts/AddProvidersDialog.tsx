import { useState } from 'react'
import type { ApiError } from '../api/ApiError'
import type { Account, Provider } from '../api/types'
import { DialogActions } from '../ui/DialogActions'
import { Modal } from '../ui/Modal'
import text from '../ui/text.module.css'
import { useConfirmAction } from '../ui/useConfirmAction'
import { ProviderChecklist } from './ProviderChecklist'
import { useProviders } from './useProviders'
import styles from './AddProvidersDialog.module.css'

interface Props {
  /** The client's accounts, so the picker can leave out their providers. */
  accounts: Account[]
  /** Resolves to null once added, or to the reason it was refused. */
  onAdd: (providerIds: string[]) => Promise<ApiError | null>
  onClose: () => void
}

/** Search the providers the client does not hold yet and pick several at once. */
export function AddProvidersDialog({ accounts, onAdd, onClose }: Props) {
  const { providers: catalogue, error } = useProviders()
  const providers = catalogue && providersNotHeld(catalogue, accounts)
  const [search, setSearch] = useState('')
  const [selected, setSelected] = useState<string[]>([])
  const add = useConfirmAction(onAdd)

  const query = search.trim().toLowerCase()
  const matches = (providers ?? []).filter((provider) => provider.name.toLowerCase().includes(query))

  function toggle(providerId: string) {
    setSelected((current) =>
      current.includes(providerId) ? current.filter((id) => id !== providerId) : [...current, providerId],
    )
  }

  return (
    <Modal title="Add providers" onClose={onClose}>
      <form
        onSubmit={(event) => {
          event.preventDefault()
          add.confirm(selected)
        }}
      >
        <input
          type="search"
          className={styles.search}
          placeholder="Search providers"
          aria-label="Search providers"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          autoFocus
        />
        {error && (
          <p role="alert" className={text.error}>
            {error}
          </p>
        )}
        {!providers && !error && <p className={text.muted}>Loading providers…</p>}
        {providers?.length === 0 && <p className={text.muted}>You've added every provider we know.</p>}
        {providers && providers.length > 0 && matches.length === 0 && <p className={text.muted}>No providers match.</p>}
        <ProviderChecklist providers={matches} selected={selected} onToggle={toggle} />
        <DialogActions
          confirmLabel={selected.length === 0 ? 'Add' : `Add ${selected.length}`}
          confirmDisabled={selected.length === 0 || add.submitting}
          error={add.error}
          onCancel={onClose}
        />
      </form>
    </Modal>
  )
}

/** The server lists every provider and refuses one already held, so the picker leaves those out. */
function providersNotHeld(providers: Provider[], accounts: Account[]): Provider[] {
  return providers.filter((provider) => !accounts.some((account) => account.provider.id === provider.id))
}
