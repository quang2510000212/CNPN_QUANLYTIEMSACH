import { act, renderHook, waitFor } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { useAsync } from './useAsync.js'

describe('useAsync', () => {
  it('loading rồi trả data', async () => {
    const fn = vi.fn().mockResolvedValue([1, 2])
    const { result } = renderHook(() => useAsync(fn, [], { initialData: [] }))
    expect(result.current.loading).toBe(true)
    expect(result.current.data).toEqual([])
    await waitFor(() => expect(result.current.loading).toBe(false))
    expect(result.current.data).toEqual([1, 2])
    expect(result.current.error).toBeNull()
  })

  it('trả error là chuỗi (ưu tiên message từ API), giữ rawError', async () => {
    const err = { response: { status: 500, data: { message: 'Máy chủ lỗi' } } }
    const { result } = renderHook(() => useAsync(() => Promise.reject(err), [], { errorMessage: 'Mặc định' }))
    await waitFor(() => expect(result.current.loading).toBe(false))
    expect(result.current.error).toBe('Máy chủ lỗi')
    expect(result.current.rawError).toBe(err)
  })

  it('dùng errorMessage khi lỗi không có message', async () => {
    const { result } = renderHook(() => useAsync(() => Promise.reject(new Error('')), [], { errorMessage: 'Mặc định' }))
    await waitFor(() => expect(result.current.error).toBe('Mặc định'))
  })

  it('fn ném lỗi đồng bộ cũng thành error', async () => {
    const { result } = renderHook(() =>
      useAsync(
        () => {
          throw new Error('')
        },
        [],
        { errorMessage: 'Hỏng' },
      ),
    )
    await waitFor(() => expect(result.current.error).toBe('Hỏng'))
  })

  it('reload gọi lại fn và bật loading, giữ data cũ trong lúc tải', async () => {
    const fn = vi.fn().mockResolvedValueOnce('a').mockResolvedValueOnce('b')
    const { result } = renderHook(() => useAsync(fn, []))
    await waitFor(() => expect(result.current.data).toBe('a'))
    act(() => result.current.reload())
    expect(result.current.loading).toBe(true)
    expect(result.current.data).toBe('a')
    await waitFor(() => expect(result.current.data).toBe('b'))
    expect(fn).toHaveBeenCalledTimes(2)
  })

  it('đổi deps thì tải lại', async () => {
    const fn = vi.fn((page) => Promise.resolve(`trang ${page}`))
    const { result, rerender } = renderHook(({ page }) => useAsync(() => fn(page), [page]), {
      initialProps: { page: 1 },
    })
    await waitFor(() => expect(result.current.data).toBe('trang 1'))
    rerender({ page: 2 })
    expect(result.current.loading).toBe(true)
    await waitFor(() => expect(result.current.data).toBe('trang 2'))
  })

  it('enabled=false không gọi fn và không loading', () => {
    const fn = vi.fn().mockResolvedValue(1)
    const { result } = renderHook(() => useAsync(fn, [], { enabled: false, initialData: 0 }))
    expect(fn).not.toHaveBeenCalled()
    expect(result.current.loading).toBe(false)
    expect(result.current.data).toBe(0)
  })

  it('bỏ qua kết quả của yêu cầu cũ khi deps đã đổi', async () => {
    let resolveFirst
    const fn = vi.fn((page) => (page === 1 ? new Promise((r) => (resolveFirst = r)) : Promise.resolve('mới')))
    const { result, rerender } = renderHook(({ page }) => useAsync(() => fn(page), [page]), {
      initialProps: { page: 1 },
    })
    rerender({ page: 2 })
    await waitFor(() => expect(result.current.data).toBe('mới'))
    await act(async () => resolveFirst('cũ'))
    expect(result.current.data).toBe('mới')
  })

  it('setData cập nhật cục bộ (giá trị hoặc hàm)', async () => {
    const { result } = renderHook(() => useAsync(() => Promise.resolve([1]), []))
    await waitFor(() => expect(result.current.data).toEqual([1]))
    act(() => result.current.setData((list) => [...list, 2]))
    expect(result.current.data).toEqual([1, 2])
    act(() => result.current.setData([9]))
    expect(result.current.data).toEqual([9])
  })
})
