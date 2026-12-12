import { describe, expect, it } from 'vitest'
import { formatDate, formatMoney } from './format.js'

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
