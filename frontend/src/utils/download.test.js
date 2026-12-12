import { describe, expect, it, vi } from 'vitest'
import { filenameFromDisposition, getBlobErrorMessage, saveFile } from './download.js'

describe('download', () => {
  it('đọc tên file từ Content-Disposition', () => {
    expect(filenameFromDisposition('attachment; filename="sach.xlsx"')).toBe('sach.xlsx')
    expect(filenameFromDisposition("attachment; filename*=UTF-8''b%C3%A1o%20c%C3%A1o.pdf")).toBe('báo cáo.pdf')
    expect(filenameFromDisposition(undefined)).toBeNull()
  })

  it('saveFile dùng tên từ header, fallback khi thiếu', () => {
    URL.createObjectURL = vi.fn(() => 'blob:x')
    URL.revokeObjectURL = vi.fn()
    const names = []
    const spy = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function () {
      names.push(this.download)
    })
    const blob = new Blob(['a'])
    saveFile({ data: blob, headers: { 'content-disposition': 'attachment; filename="a.xlsx"' } }, 'mac-dinh.xlsx')
    saveFile({ data: blob, headers: {} }, 'mac-dinh.xlsx')
    saveFile(blob, 'bien-nhan-1.pdf')
    expect(names).toEqual(['a.xlsx', 'mac-dinh.xlsx', 'bien-nhan-1.pdf'])
    spy.mockRestore()
  })

  it('getBlobErrorMessage đọc message từ blob JSON', async () => {
    const blob = new Blob([JSON.stringify({ message: 'Kỳ báo cáo quá dài' })], { type: 'application/json' })
    expect(await getBlobErrorMessage({ response: { data: blob } }, 'x')).toBe('Kỳ báo cáo quá dài')
    expect(await getBlobErrorMessage({ response: { data: new Blob(['<html>']) } }, 'fb')).toBe('fb')
    expect(await getBlobErrorMessage({ response: { data: { message: 'm' } } }, 'fb')).toBe('m')
    expect(await getBlobErrorMessage({}, 'fb')).toBe('fb')
  })
})
