import type { Status } from '../api/types'

export const STATUS_LABEL: Record<Status, string> = {
  MISSING: 'Missing',
  UPLOADED: 'Uploaded',
  OUTDATED: 'Outdated',
}
