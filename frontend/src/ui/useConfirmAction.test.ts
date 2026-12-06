import { act, renderHook } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { useConfirmAction } from './useConfirmAction'

describe('useConfirmAction', () => {
  it('is submitting while the action is in flight, and passes it the value', async () => {
    let finish!: (failure: Error | null) => void
    const action = vi.fn().mockReturnValue(new Promise((resolve) => (finish = resolve)))
    const { result } = renderHook(() => useConfirmAction<string>(action))

    act(() => {
      result.current.confirm('hsbc.pdf')
    })
    expect(action).toHaveBeenCalledWith('hsbc.pdf')
    expect(result.current.submitting).toBe(true)

    await act(async () => finish(null))
    expect(result.current.submitting).toBe(false)
    expect(result.current.error).toBeNull()
  })

  it('keeps the reason when the action fails, and clears it on the next try', async () => {
    const action = vi.fn().mockResolvedValueOnce(new Error('Not today.')).mockResolvedValue(null)
    const { result } = renderHook(() => useConfirmAction<string>(action))

    await act(() => result.current.confirm('first'))
    expect(result.current.error).toBe('Not today.')

    await act(() => result.current.confirm('second'))
    expect(result.current.error).toBeNull()
  })
})
