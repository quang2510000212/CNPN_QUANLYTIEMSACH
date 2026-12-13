import { describe, expect, it } from 'vitest'
import { formatDate, formatMoney, formatMonth } from './format.js'

describe('format', () => {
  it('formatMoney dùng dấu chấm ngăn cách và hậu tố đ', () => {
    expect(formatMoney(30000)).toBe('30.000 đ')
    expect(formatMoney(0)).toBe('0 đ')
    expect(formatMoney(1250000)).toBe('1.250.000 đ')
    expect(formatMoney(null)).toBe('0 đ')
  })

  it('formatDate dd/MM/yyyy', () => {
    expect(formatDate('2026-12-14')).toBe('14/12/2026')
    expect(formatDate(null)).toBe('')
  })
})

describe('format bổ sung', () => {
  it('formatDate nhận cả ISO datetime', () => {
    expect(formatDate('2026-01-05T10:30:00')).toBe('05/01/2026')
  })

  it('formatMonth đổi yyyy-MM thành MM/yyyy', () => {
    expect(formatMonth('2026-01')).toBe('01/2026')
    expect(formatMonth('2026-12-31')).toBe('12/2026')
    expect(formatMonth('không hợp lệ')).toBe('không hợp lệ')
    expect(formatMonth(null)).toBe('')
    expect(formatMonth(undefined)).toBe('')
  })
})
