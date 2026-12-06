import type { ReactNode } from 'react'
import styles from './Card.module.css'

/** The page's main card, with a title and something optional on the right of it. */
export function Card({ title, aside, children }: { title: string; aside?: ReactNode; children: ReactNode }) {
  return (
    <main className={styles.card}>
      <header className={styles.header}>
        <h1 className={styles.title}>{title}</h1>
        {aside && <span className={styles.aside}>{aside}</span>}
      </header>
      {children}
    </main>
  )
}
