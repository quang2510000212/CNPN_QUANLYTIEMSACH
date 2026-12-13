import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import dayjs from 'dayjs'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as api from '../../api/reports.js'
import ExportReportsTab from './ExportReportsTab.jsx'
import { validatePeriod } from './period.js'

vi.mock('../../api/reports.js')

let click
beforeEach(() => {
  vi.resetAllMocks()
  URL.createObjectURL = vi.fn(() => 'blob:rp')
  URL.revokeObjectURL = vi.fn()
  click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
})

async function pickRange(user, label, from, to) {
  const pickers = document.querySelectorAll('.ant-picker-range')
  const idx = label.includes('Mượn') ? 0 : 1
  const [start, end] = pickers[idx].querySelectorAll('input')
  await user.click(start)
  await user.type(start, `${from}{Enter}`)
  await user.type(end, `${to}{Enter}`)
}

describe('validatePeriod', () => {
  it('bắt buộc chọn kỳ và tối đa 366 ngày', () => {
    expect(validatePeriod(null)).toMatch(/chọn kỳ/)
    expect(validatePeriod([dayjs('2026-01-01'), dayjs('2026-12-31')])).toBeNull()
    expect(validatePeriod([dayjs('2025-01-01'), dayjs('2026-01-02')])).toMatch(/tối đa 366/)
  })
})

describe('Xuất báo cáo (KAN-132)', () => {
  it('Quá hạn: tải PDF và Excel không cần kỳ', async () => {
    api.downloadReport.mockResolvedValue({ data: new Blob(['x']), headers: {} })
    const user = userEvent.setup()
    render(<ExportReportsTab />)
    const pdfButtons = screen.getAllByRole('button', { name: /PDF/ })
    await user.click(pdfButtons[1])
    await waitFor(() => expect(api.downloadReport).toHaveBeenCalledWith('overdue', { format: 'pdf' }))
    await user.click(screen.getAllByRole('button', { name: /Excel/ })[1])
    await waitFor(() => expect(api.downloadReport).toHaveBeenCalledWith('overdue', { format: 'xlsx' }))
    await waitFor(() => expect(click).toHaveBeenCalledTimes(2))
  })

  it('báo lỗi khi chưa chọn kỳ, không gọi API', async () => {
    const user = userEvent.setup()
    render(<ExportReportsTab />)
    await user.click(screen.getAllByRole('button', { name: /PDF/ })[0])
    expect(await screen.findByText('Vui lòng chọn kỳ báo cáo')).toBeInTheDocument()
    expect(api.downloadReport).not.toHaveBeenCalled()
  })

  it('kỳ hợp lệ: gọi API với from/to YYYY-MM-DD', async () => {
    api.downloadReport.mockResolvedValue({
      data: new Blob(['x']),
      headers: { 'content-disposition': 'attachment; filename="muon-tra.xlsx"' },
    })
    const user = userEvent.setup()
    render(<ExportReportsTab />)
    await pickRange(user, 'Mượn', '01/01/2026', '31/01/2026')
    await user.click(screen.getAllByRole('button', { name: /Excel/ })[0])
    await waitFor(() =>
      expect(api.downloadReport).toHaveBeenCalledWith('loans', { from: '2026-01-01', to: '2026-01-31', format: 'xlsx' }),
    )
  })

  it('kỳ quá 366 ngày bị chặn phía client', async () => {
    const user = userEvent.setup()
    render(<ExportReportsTab />)
    await pickRange(user, 'Tiền phạt', '01/01/2025', '31/12/2026')
    await user.click(screen.getAllByRole('button', { name: /PDF/ })[2])
    expect(await screen.findByText('Kỳ báo cáo tối đa 366 ngày')).toBeInTheDocument()
    expect(api.downloadReport).not.toHaveBeenCalled()
  })

  it('hiện message lỗi 400 từ blob JSON', async () => {
    const blob = new Blob([JSON.stringify({ message: 'Ngày bắt đầu phải trước ngày kết thúc' })], {
      type: 'application/json',
    })
    api.downloadReport.mockRejectedValue({ response: { status: 400, data: blob } })
    const user = userEvent.setup()
    render(<ExportReportsTab />)
    await user.click(screen.getAllByRole('button', { name: /PDF/ })[1])
    expect(await screen.findByText('Ngày bắt đầu phải trước ngày kết thúc')).toBeInTheDocument()
  })
})
