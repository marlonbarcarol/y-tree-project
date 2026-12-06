import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError } from '../api/ApiError'
import { HttpStatus } from '../api/HttpStatus'
import { account } from '../test/fixtures'
import { UploadDialog } from './UploadDialog'

function renderDialog(onUpload = vi.fn().mockResolvedValue(null)) {
  const onClose = vi.fn()
  render(<UploadDialog account={account('HSBC', 'MISSING')} onUpload={onUpload} onClose={onClose} />)
  return { onUpload, onClose }
}

/** jsdom can't type into a date input, so set the value as the browser would. */
function enterStatementDate(date: string) {
  fireEvent.change(screen.getByLabelText('Date on the statement'), { target: { value: date } })
}

afterEach(() => {
  vi.useRealTimers()
})

describe('UploadDialog', () => {
  it('is named after the provider it uploads for', () => {
    renderDialog()

    expect(screen.getByRole('dialog', { name: 'Upload a statement for HSBC' })).toBeInTheDocument()
  })

  it('sends the typed file name, trimmed, with the statement date', async () => {
    const { onUpload } = renderDialog()

    await userEvent.type(screen.getByLabelText('Statement file name'), '  hsbc.pdf ')
    enterStatementDate('2026-12-01')
    await userEvent.click(screen.getByRole('button', { name: 'Upload' }))

    expect(onUpload).toHaveBeenCalledWith({ fileName: 'hsbc.pdf', statementDate: '2026-12-01' })
  })

  it('sends nothing until both fields are filled in', async () => {
    const { onUpload } = renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Upload' }))
    await userEvent.type(screen.getByLabelText('Statement file name'), 'hsbc.pdf')
    await userEvent.click(screen.getByRole('button', { name: 'Upload' }))

    expect(onUpload).not.toHaveBeenCalled()
  })

  it('offers no statement date after today, in UTC', () => {
    vi.useFakeTimers({ now: new Date('2026-07-05T23:30:00Z'), toFake: ['Date'] })
    renderDialog()

    expect(screen.getByLabelText('Date on the statement')).toHaveAttribute('max', '2026-07-05')
  })

  it('shows why the server refused the statement', async () => {
    const refusal = new ApiError(HttpStatus.BAD_REQUEST, 'The statement date cannot be in the future.')
    renderDialog(vi.fn().mockResolvedValue(refusal))

    await userEvent.type(screen.getByLabelText('Statement file name'), 'hsbc.pdf')
    enterStatementDate('2026-12-01')
    await userEvent.click(screen.getByRole('button', { name: 'Upload' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('The statement date cannot be in the future.')
  })

  it('blocks a second upload while the first is in flight', async () => {
    renderDialog(vi.fn().mockReturnValue(new Promise(() => {})))

    await userEvent.type(screen.getByLabelText('Statement file name'), 'hsbc.pdf')
    enterStatementDate('2026-12-01')
    await userEvent.click(screen.getByRole('button', { name: 'Upload' }))

    expect(screen.getByRole('button', { name: 'Uploading…' })).toBeDisabled()
  })

  it('closes on Cancel without uploading', async () => {
    const { onUpload, onClose } = renderDialog()

    await userEvent.click(screen.getByRole('button', { name: 'Cancel' }))

    expect(onClose).toHaveBeenCalledOnce()
    expect(onUpload).not.toHaveBeenCalled()
  })
})
