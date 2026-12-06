/** Every date is a UTC date, as on the server, whatever the browser's time zone. */
const UTC: Intl.DateTimeFormatOptions = { timeZone: 'UTC' }

const DAY_MONTH_YEAR: Intl.DateTimeFormatOptions = { day: 'numeric', month: 'short', year: 'numeric', ...UTC }

/** Formats a calendar date such as "2026-11-05" as "5 Nov 2026". It is read, and shown, as a UTC date. */
export function formatDate(isoDate: string): string {
  return new Date(isoDate).toLocaleDateString('en-GB', DAY_MONTH_YEAR)
}

/** Formats a moment, such as "2026-12-05T10:00:00Z", as its UTC date. */
export function formatTimestamp(isoInstant: string): string {
  return new Date(isoInstant).toLocaleDateString('en-GB', DAY_MONTH_YEAR)
}

/** Today's UTC date as "YYYY-MM-DD", the date the server checks statement dates against. */
export function todayInUtc(): string {
  return new Date().toISOString().slice(0, 10)
}
