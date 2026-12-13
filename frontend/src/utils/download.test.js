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

describe('download bổ sung', () => {
  it('filenameFromDisposition xử lý filename* hỏng và dạng không có dấu nháy', () => {
    expect(filenameFromDisposition("attachment; filename*=UTF-8''%E0%A4%A; filename=ok.pdf")).toBe('ok.pdf')
    expect(filenameFromDisposition('attachment; filename=plain.xlsx')).toBe('plain.xlsx')
    expect(filenameFromDisposition('attachment')).toBeNull()
  })

  it('saveFile đọc header kiểu Headers và thu hồi URL sau 10 giây', () => {
    vi.useFakeTimers()
    URL.createObjectURL = vi.fn(() => 'blob:y')
    URL.revokeObjectURL = vi.fn()
    const spy = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    const headers = new Headers({ 'content-disposition': 'attachment; filename="h.pdf"' })
    expect(saveFile({ data: new Blob(['a']), headers })).toBe('h.pdf')
    expect(URL.revokeObjectURL).not.toHaveBeenCalled()
    vi.advanceTimersByTime(10000)
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:y')
    expect(document.querySelector('a[download]')).toBeNull()
    spy.mockRestore()
    vi.useRealTimers()
  })

  it('saveFile dùng tên mặc định khi không truyền fallback', () => {
    URL.createObjectURL = vi.fn(() => 'blob:z')
    URL.revokeObjectURL = vi.fn()
    const spy = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    expect(saveFile(new Blob(['a']))).toBe('tai-xuong')
    spy.mockRestore()
  })

  it('getBlobErrorMessage dùng fallback mặc định khi blob JSON không có message', async () => {
    const blob = new Blob([JSON.stringify({})], { type: 'application/json' })
    expect(await getBlobErrorMessage({ response: { data: blob } })).toBe('Đã xảy ra lỗi, vui lòng thử lại')
  })
})
