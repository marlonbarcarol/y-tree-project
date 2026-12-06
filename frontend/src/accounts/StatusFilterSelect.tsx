import type { Status } from '../api/types'
import type { StatusFilter } from './readiness'
import { STATUS_LABEL } from './statusLabel'
import styles from './StatusFilterSelect.module.css'

const OPTIONS: Status[] = ['MISSING', 'OUTDATED', 'UPLOADED']

interface Props {
  value: StatusFilter
  onChange: (filter: StatusFilter) => void
}

export function StatusFilterSelect({ value, onChange }: Props) {
  return (
    <label className={styles.filter}>
      Filter
      <select value={value} onChange={(event) => onChange(event.target.value as StatusFilter)}>
        <option value="ALL">All statuses</option>
        {OPTIONS.map((status) => (
          <option key={status} value={status}>
            {STATUS_LABEL[status]}
          </option>
        ))}
      </select>
    </label>
  )
}
