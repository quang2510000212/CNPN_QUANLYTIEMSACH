import { act, renderHook } from '@testing-library/react'
import { describe, expect, it } from 'vitest'
import { setViewportWidth } from '../test/viewport.js'
import { useIsMobile, useIsXs, useOverlayWidth } from './useResponsive.js'

describe('useResponsive', () => {
  it('desktop 1280px: không phải mobile, giữ kích thước desktop', () => {
    expect(renderHook(() => useIsMobile()).result.current).toBe(false)
    expect(renderHook(() => useIsXs()).result.current).toBe(false)
    expect(renderHook(() => useOverlayWidth(560)).result.current).toBe(560)
  })

  it('tablet 800px: mobile (< lg) nhưng chưa xs, overlay vẫn giữ kích thước', () => {
    setViewportWidth(800)
    expect(renderHook(() => useIsMobile()).result.current).toBe(true)
    expect(renderHook(() => useIsXs()).result.current).toBe(false)
    expect(renderHook(() => useOverlayWidth(560)).result.current).toBe(560)
  })

  it('điện thoại 400px: xs, Drawer/Modal rộng 100%', () => {
    setViewportWidth(400)
    expect(renderHook(() => useIsXs()).result.current).toBe(true)
    expect(renderHook(() => useOverlayWidth(560)).result.current).toBe('100%')
  })

  it('cập nhật khi đổi kích thước cửa sổ', () => {
    const { result } = renderHook(() => useOverlayWidth(640))
    expect(result.current).toBe(640)
    act(() => setViewportWidth(320))
    expect(result.current).toBe('100%')
    act(() => setViewportWidth(1280))
    expect(result.current).toBe(640)
  })
})
