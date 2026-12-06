import type { ComponentProps } from 'react'
import styles from './Button.module.css'

type Variant = 'default' | 'primary' | 'dashed' | 'icon'

type Props = ComponentProps<'button'> & { variant?: Variant }

/** A button that never submits a form by accident: pass type="submit" when it should. */
export function Button({ variant = 'default', type = 'button', className, ...props }: Props) {
  const classes = [styles.button, variant !== 'default' && styles[variant], className].filter(Boolean).join(' ')
  return <button type={type} className={classes} {...props} />
}
