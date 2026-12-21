import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as api from '../../api/fines.js'
import * as readersApi from '../../api/readers.js'
import FinesPage from './FinesPage.jsx'

vi.mock('../../api/fines.js')
vi.mock('../../api/readers.js')

const reader = { id: 7, cardNumber: 'DG000123', fullName: 'Nguyễn Văn A' }
const fines = [
  { id: 1, reader, loanItemId: 1, bookTitle: 'Clean Code', amount: 55000, reason: 'OVERDUE', status: 'UNPAID', createdAt: '2026-12-10T00:00:00Z', paidAt: null },
  { id: 2, reader, loanItemId: 2, bookTitle: 'Dune', amount: 120000, reason: 'LOST', status: 'PAID', createdAt: '2026-12-01T00:00:00Z', paidAt: '2026-12-05T00:00:00Z' },
]
const page = (content) => ({ content, page: 0, size: 10, totalElements: content.length, totalPages: 1 })
const rowOf = (text) => screen.getByText(text).closest('tr')

beforeEach(() => {
  vi.resetAllMocks()
  api.fetchFines.mockResolvedValue(page(fines))
})

describe('FinesPage', () => {
  it('hiển thị khoản phạt, tiền định dạng vi-VN, nút theo trạng thái', async () => {
    render(<FinesPage />)
    expect(await screen.findByText('Clean Code')).toBeInTheDocument()
    expect(api.fetchFines).toHaveBeenCalledWith({ status: undefined, readerId: undefined, page: 0, size: 10 })
    expect(screen.getByText('55.000 đ')).toBeInTheDocument()
    expect(screen.getByText('120.000 đ')).toBeInTheDocument()
    expect(screen.getByText('Trả trễ')).toBeInTheDocument()
    expect(within(rowOf('Clean Code')).getByRole('button', { name: 'Thu tiền' })).toBeInTheDocument()
    expect(within(rowOf('Clean Code')).queryByRole('button', { name: 'Biên nhận' })).not.toBeInTheDocument()
    expect(within(rowOf('Dune')).getByRole('button', { name: 'Biên nhận' })).toBeInTheDocument()
  })

  it('lỗi tải: hiện message API', async () => {
    api.fetchFines.mockRejectedValue({ response: { data: { message: 'Lỗi khoản phạt' } } })
    render(<FinesPage />)
    expect(await screen.findByText('Lỗi khoản phạt')).toBeInTheDocument()
  })

  it('rỗng', async () => {
    api.fetchFines.mockResolvedValue(page([]))
    render(<FinesPage />)
    expect(await screen.findByText('Không có khoản phạt nào')).toBeInTheDocument()
  })

  it('lọc theo trạng thái gọi lại API và về trang đầu', async () => {
    const user = userEvent.setup()
    render(<FinesPage />)
    await screen.findByText('Clean Code')
    await user.click(screen.getAllByRole('combobox')[0])
    await user.click(await screen.findByText('Chưa đóng', { selector: '.ant-select-item-option-content' }))
    await waitFor(() =>
      expect(api.fetchFines).toHaveBeenLastCalledWith({ status: 'UNPAID', readerId: undefined, page: 0, size: 10 }),
    )
  })

  it('lọc theo độc giả: tìm qua GET /api/readers?keyword rồi lọc readerId', async () => {
    readersApi.fetchReaders.mockResolvedValue({ content: [reader], totalElements: 1 })
    const user = userEvent.setup()
    render(<FinesPage />)
    await screen.findByText('Clean Code')
    await user.type(screen.getAllByRole('combobox')[1], 'DG0001')
    await waitFor(() => expect(readersApi.fetchReaders).toHaveBeenCalledWith({ keyword: 'DG0001', page: 0, size: 20 }))
    await user.click(await screen.findByText('Nguyễn Văn A (DG000123)', { selector: '.ant-select-item-option-content' }))
    await waitFor(() =>
      expect(api.fetchFines).toHaveBeenLastCalledWith({ status: undefined, readerId: 7, page: 0, size: 10 }),
    )
  })

  it('Thu tiền: xác nhận, POST pay và đổi sang Đã đóng kèm nút Biên nhận', async () => {
    api.payFine.mockResolvedValue({ ...fines[0], status: 'PAID', paidAt: '2026-12-12T00:00:00Z' })
    const user = userEvent.setup()
    render(<FinesPage />)
    await screen.findByText('Clean Code')
    await user.click(within(rowOf('Clean Code')).getByRole('button', { name: 'Thu tiền' }))
    await user.click(document.querySelector('.ant-popconfirm .ant-btn-primary'))
    await waitFor(() => expect(api.payFine).toHaveBeenCalledWith(1))
    await waitFor(() =>
      expect(within(rowOf('Clean Code')).getByRole('button', { name: 'Biên nhận' })).toBeInTheDocument(),
    )
  })

  it('Thu tiền lỗi: hiện message API', async () => {
    api.payFine.mockRejectedValue({ response: { status: 400, data: { message: 'Khoản phạt đã được thu' } } })
    const user = userEvent.setup()
    render(<FinesPage />)
    await screen.findByText('Clean Code')
    await user.click(within(rowOf('Clean Code')).getByRole('button', { name: 'Thu tiền' }))
    await user.click(document.querySelector('.ant-popconfirm .ant-btn-primary'))
    expect(await screen.findByText('Khoản phạt đã được thu')).toBeInTheDocument()
  })

  it('Biên nhận: tải blob và lưu file bien-nhan-{id}.pdf', async () => {
    const blob = new Blob(['%PDF'], { type: 'application/pdf' })
    api.fetchFineReceipt.mockResolvedValue(blob)
    URL.createObjectURL = vi.fn(() => 'blob:fake')
    URL.revokeObjectURL = vi.fn()
    const clicked = []
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(function () {
      clicked.push({ href: this.href, download: this.download })
    })
    const user = userEvent.setup()
    render(<FinesPage />)
    await screen.findByText('Dune')
    await user.click(within(rowOf('Dune')).getByRole('button', { name: 'Biên nhận' }))
    await waitFor(() => expect(api.fetchFineReceipt).toHaveBeenCalledWith(2))
    await waitFor(() => expect(clicked).toEqual([{ href: 'blob:fake', download: 'bien-nhan-2.pdf' }]))
    expect(URL.createObjectURL).toHaveBeenCalledWith(blob)
    click.mockRestore()
  })
})
