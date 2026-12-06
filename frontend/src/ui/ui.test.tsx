import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import type { FormEvent } from 'react'
import { describe, expect, it, vi } from 'vitest'
import { Button } from './Button'
import { DialogActions } from './DialogActions'
import { Modal } from './Modal'

function submitSpy() {
  return vi.fn((event: FormEvent) => event.preventDefault())
}

describe('Button', () => {
  it('submits a form only when asked to', async () => {
    const onSubmit = submitSpy()
    render(
      <form onSubmit={onSubmit}>
        <Button>Cancel</Button>
        <Button type="submit">Save</Button>
      </form>,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    expect(onSubmit).not.toHaveBeenCalled()

    await userEvent.click(screen.getByRole('button', { name: 'Save' }))
    expect(onSubmit).toHaveBeenCalledOnce()
  })
})

describe('Modal', () => {
  it('is a dialog named by its title', () => {
    render(
      <Modal title="Add providers" onClose={vi.fn()}>
        <p>Pick some.</p>
      </Modal>,
    )

    expect(screen.getByRole('dialog', { name: 'Add providers' })).toHaveTextContent('Pick some.')
  })

  it('closes when the browser cancels it, as Escape does', () => {
    const onClose = vi.fn()
    render(
      <Modal title="Add providers" onClose={onClose}>
        <p>Pick some.</p>
      </Modal>,
    )

    fireEvent(screen.getByRole('dialog'), new Event('cancel'))

    expect(onClose).toHaveBeenCalledOnce()
  })
})

describe('DialogActions', () => {
  it('confirms by submitting the form, and cancels without submitting', async () => {
    const onSubmit = submitSpy()
    const onCancel = vi.fn()
    render(
      <form onSubmit={onSubmit}>
        <DialogActions confirmLabel="Upload" onCancel={onCancel} />
      </form>,
    )

    await userEvent.click(screen.getByRole('button', { name: 'Cancel' }))
    expect(onCancel).toHaveBeenCalledOnce()
    expect(onSubmit).not.toHaveBeenCalled()

    await userEvent.click(screen.getByRole('button', { name: 'Upload' }))
    expect(onSubmit).toHaveBeenCalledOnce()
  })

  it('shows why the last confirm failed, and can disable confirming', () => {
    render(<DialogActions confirmLabel="Upload" confirmDisabled error="Not today." onCancel={vi.fn()} />)

    expect(screen.getByRole('alert')).toHaveTextContent('Not today.')
    expect(screen.getByRole('button', { name: 'Upload' })).toBeDisabled()
  })
})
