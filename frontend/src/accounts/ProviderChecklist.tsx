import type { Provider } from '../api/types'
import styles from './ProviderChecklist.module.css'

interface Props {
  providers: Provider[]
  selected: string[]
  onToggle: (providerId: string) => void
}

export function ProviderChecklist({ providers, selected, onToggle }: Props) {
  return (
    <ul className={styles.list}>
      {providers.map((provider) => (
        <li key={provider.id}>
          <label className={styles.option}>
            <input type="checkbox" checked={selected.includes(provider.id)} onChange={() => onToggle(provider.id)} />
            {provider.name}
          </label>
        </li>
      ))}
    </ul>
  )
}
