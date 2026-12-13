import { describe, expect, it } from 'vitest'
import { getErrorMessage, toFormFieldErrors } from './errors.js'

describe('errors', () => {
  it('getErrorMessage ưu tiên message của API, không có thì dùng fallback', () => {
    expect(getErrorMessage({ response: { data: { message: 'Sai ISBN' } } })).toBe('Sai ISBN')
    expect(getErrorMessage({}, 'Mặc định')).toBe('Mặc định')
    expect(getErrorMessage(undefined)).toBe('Đã xảy ra lỗi, vui lòng thử lại')
  })

  it('toFormFieldErrors chuyển fieldErrors sang định dạng antd', () => {
    const error = { response: { data: { fieldErrors: [{ field: 'isbn', message: 'Đã tồn tại' }] } } }
    expect(toFormFieldErrors(error)).toEqual([{ name: 'isbn', errors: ['Đã tồn tại'] }])
    expect(toFormFieldErrors({ response: { data: {} } })).toEqual([])
    expect(toFormFieldErrors(null)).toEqual([])
  })
})
