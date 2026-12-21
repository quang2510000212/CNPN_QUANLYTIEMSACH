import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthContext, defaultAuthValue } from '../../auth/AuthContext.js'
import * as api from '../../api/loans.js'
import LoanCreatePage from './LoanCreatePage.jsx'
import LoanListPage from './LoanListPage.jsx'
import ReturnPage from './ReturnPage.jsx'

vi.mock('../../api/loans.js')

const reader = { id: 7, cardNumber: 'DG000123', fullName: 'Nguyễn Văn A', type: 'STUDENT', cardExpiry: '2027-12-14' }
const eligible = { reader, eligible: true, reasons: [], activeLoans: 3, maxBooks: 5, unpaidFines: 0 }
const page = (content) => ({ content, page: 0, size: 10, totalElements: content.length, totalPages: 1 })

beforeEach(() => {
  vi.resetAllMocks()
})

describe('LoanCreatePage', () => {
  const checkCard = async (user, card = 'DG000123') => {
    await user.type(screen.getByPlaceholderText('Nhập hoặc quét mã thẻ'), card)
    await user.click(screen.getByRole('button', { name: /Kiểm tra/ }))
  }

  it('đủ điều kiện: hiện thông tin độc giả, đang mượn x/max', async () => {
    api.checkLoanEligibility.mockResolvedValue(eligible)
    const user = userEvent.setup()
    render(<LoanCreatePage />)
    await checkCard(user)
    expect(await screen.findByText('Đủ điều kiện')).toBeInTheDocument()
    expect(api.checkLoanEligibility).toHaveBeenCalledWith('DG000123')
    expect(screen.getByText('Nguyễn Văn A')).toBeInTheDocument()
    expect(screen.getByText('Sinh viên')).toBeInTheDocument()
    expect(screen.getByText('3/5')).toBeInTheDocument()
    expect(screen.getByPlaceholderText(/Nhập hoặc quét barcode/)).toBeInTheDocument()
  })

  it('không đủ điều kiện: liệt kê lý do và không cho nhập sách', async () => {
    api.checkLoanEligibility.mockResolvedValue({
      ...eligible, eligible: false, reasons: ['Thẻ đã hết hạn', 'Còn nợ phạt'], unpaidFines: 2,
    })
    const user = userEvent.setup()
    render(<LoanCreatePage />)
    await checkCard(user)
    expect(await screen.findByText('Thẻ đã hết hạn')).toBeInTheDocument()
    expect(screen.getByText('Còn nợ phạt')).toBeInTheDocument()
    expect(screen.getByText('Không đủ điều kiện')).toBeInTheDocument()
    expect(screen.queryByPlaceholderText(/Nhập hoặc quét barcode/)).not.toBeInTheDocument()
  })

  it('lỗi 404 khi kiểm tra thẻ: hiện message API', async () => {
    api.checkLoanEligibility.mockRejectedValue({ response: { status: 404, data: { message: 'Không tìm thấy thẻ' } } })
    const user = userEvent.setup()
    render(<LoanCreatePage />)
    await checkCard(user, 'XXX')
    expect(await screen.findByText('Không tìm thấy thẻ')).toBeInTheDocument()
  })

  it('thêm barcode, chặn trùng, giới hạn số còn được mượn, xóa dòng', async () => {
    api.checkLoanEligibility.mockResolvedValue({ ...eligible, activeLoans: 3 }) // còn 2
    const user = userEvent.setup()
    render(<LoanCreatePage />)
    await checkCard(user)
    const input = await screen.findByPlaceholderText(/Nhập hoặc quét barcode/)
    await user.type(input, 'BC-1{Enter}')
    await user.type(input, 'BC-1{Enter}')
    expect(await screen.findByText('Mã BC-1 đã có trong danh sách')).toBeInTheDocument()
    await user.type(input, 'BC-2{Enter}')
    await user.type(input, 'BC-3{Enter}')
    expect(await screen.findByText('Độc giả chỉ còn được mượn tối đa 2 cuốn')).toBeInTheDocument()
    expect(screen.getByText('BC-1')).toBeInTheDocument()
    expect(screen.getByText('BC-2')).toBeInTheDocument()
    expect(screen.queryByText('BC-3')).not.toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Xóa BC-1' }))
    expect(screen.queryByText('BC-1')).not.toBeInTheDocument()
  })

  it('Lập phiếu: POST rồi hiện kết quả với hạn trả và nút Phiếu mới', async () => {
    api.checkLoanEligibility.mockResolvedValue(eligible)
    api.createLoan.mockResolvedValue({
      id: 99, reader, createdAt: '2026-12-12T00:00:00Z', createdBy: 'tt',
      items: [{ id: 1, copyBarcode: 'BC-1', book: { id: 1, title: 'Clean Code' }, dueDate: '2026-12-26' }],
    })
    const user = userEvent.setup()
    render(<LoanCreatePage />)
    await checkCard(user)
    expect(await screen.findByRole('button', { name: 'Lập phiếu' })).toBeDisabled()
    await user.type(await screen.findByPlaceholderText(/Nhập hoặc quét barcode/), 'BC-1{Enter}')
    await user.click(screen.getByRole('button', { name: 'Lập phiếu' }))
    await waitFor(() => expect(api.createLoan).toHaveBeenCalledWith({ readerId: 7, barcodes: ['BC-1'] }))
    expect(await screen.findByText('Đã lập phiếu mượn #99')).toBeInTheDocument()
    expect(screen.getByText('Clean Code')).toBeInTheDocument()
    expect(screen.getByText('26/12/2026')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Phiếu mới' }))
    expect(screen.getByPlaceholderText('Nhập hoặc quét mã thẻ')).toHaveValue('')
  })

  it('Lập phiếu lỗi 400: hiện lý do và giữ danh sách', async () => {
    api.checkLoanEligibility.mockResolvedValue(eligible)
    api.createLoan.mockRejectedValue({ response: { status: 400, data: { message: 'Bản sao BC-1 đang được mượn' } } })
    const user = userEvent.setup()
    render(<LoanCreatePage />)
    await checkCard(user)
    await user.type(await screen.findByPlaceholderText(/Nhập hoặc quét barcode/), 'BC-1{Enter}')
    await user.click(screen.getByRole('button', { name: 'Lập phiếu' }))
    expect(await screen.findByText('Bản sao BC-1 đang được mượn')).toBeInTheDocument()
    expect(screen.getByText('BC-1')).toBeInTheDocument()
  })
})

describe('LoanListPage', () => {
  const loans = [
    {
      id: 5, reader, createdAt: '2026-12-01T00:00:00Z', createdBy: 'tt',
      items: [
        { id: 1, copyBarcode: 'BC-1', book: { id: 1, title: 'Clean Code' }, dueDate: '2026-12-15', returnedAt: null, condition: null },
        { id: 2, copyBarcode: 'BC-2', book: { id: 2, title: 'Refactoring' }, dueDate: '2026-12-15', returnedAt: '2026-12-10T00:00:00Z', condition: 'GOOD' },
      ],
    },
  ]

  it('tab Phiếu mượn: gọi API, lọc trạng thái, mở rộng dòng xem sách', async () => {
    api.fetchLoans.mockResolvedValue(page(loans))
    const user = userEvent.setup()
    render(<LoanListPage />)
    expect(await screen.findByText('Nguyễn Văn A (DG000123)')).toBeInTheDocument()
    expect(api.fetchLoans).toHaveBeenCalledWith({ page: 0, size: 10 })

    await user.click(screen.getByRole('switch'))
    await waitFor(() => expect(api.fetchLoans).toHaveBeenLastCalledWith({ overdue: true, page: 0, size: 10 }))

    await user.click(screen.getByRole('button', { name: /Expand row/i }))
    expect(await screen.findByText('Clean Code')).toBeInTheDocument()
    expect(screen.getByText('Refactoring')).toBeInTheDocument()
  })

  it('tab Phiếu mượn: lỗi API', async () => {
    api.fetchLoans.mockRejectedValue({ response: { data: { message: 'Lỗi tải phiếu' } } })
    render(<LoanListPage />)
    expect(await screen.findByText('Lỗi tải phiếu')).toBeInTheDocument()
  })

  it('tab Đặt trước: gọi GET /api/reservations', async () => {
    api.fetchLoans.mockResolvedValue(page([]))
    api.fetchReservations.mockResolvedValue(
      page([
        { id: 1, book: { id: 1, title: 'Dune' }, reader, status: 'READY', queuePosition: 1, createdAt: '2026-12-10T00:00:00Z', holdUntil: '2026-12-15' },
      ]),
    )
    const user = userEvent.setup()
    render(<LoanListPage />)
    await user.click(screen.getByRole('tab', { name: 'Đặt trước' }))
    const row = (await screen.findByText('Dune')).closest('tr')
    expect(within(row).getByText('Sẵn sàng – nhận trước 15/12/2026')).toBeInTheDocument()
    expect(api.fetchReservations).toHaveBeenCalledWith({ page: 0, size: 10 })
  })
})

describe('ReturnPage', () => {
  const scanData = (id, barcode, title, overdueDays = 0, estimatedFine = 0) => ({
    loanItem: { id, copyBarcode: barcode, book: { id, title }, dueDate: '2026-12-01' },
    loan: { id: 5 },
    reader,
    overdueDays,
    estimatedFine,
  })
  const renderReturn = () =>
    render(
      <MemoryRouter>
        <ReturnPage />
      </MemoryRouter>,
    )

  it('quét barcode: thêm dòng với số ngày trễ, phạt dự kiến; chặn trùng; mã lạ báo lỗi API', async () => {
    api.fetchLoanItemByBarcode.mockImplementation(async (code) => {
      if (code === 'BC-1') return scanData(1, 'BC-1', 'Clean Code', 11, 55000)
      throw { response: { status: 404, data: { message: 'Bản sao không có lượt mượn đang mở' } } }
    })
    const user = userEvent.setup()
    renderReturn()
    const input = screen.getByPlaceholderText(/Nhập hoặc quét barcode/)
    await user.type(input, 'BC-1{Enter}')
    expect(await screen.findByText('Clean Code')).toBeInTheDocument()
    expect(api.fetchLoanItemByBarcode).toHaveBeenCalledWith('BC-1')
    expect(screen.getByText('11')).toBeInTheDocument()
    expect(screen.getAllByText('55.000 đ').length).toBeGreaterThan(0)
    expect(screen.getByText('01/12/2026')).toBeInTheDocument()

    await user.type(input, 'BC-1{Enter}')
    expect(await screen.findByText('Mã BC-1 đã có trong danh sách trả')).toBeInTheDocument()
    expect(api.fetchLoanItemByBarcode).toHaveBeenCalledTimes(1)

    await user.type(input, 'ZZZ{Enter}')
    expect(await screen.findByText('Bản sao không có lượt mượn đang mở')).toBeInTheDocument()
    expect(screen.getAllByText('Clean Code')).toHaveLength(1)
  })

  it('xác nhận trả: gửi tình trạng đã chọn, hiện sách đã trả, phạt phát sinh, tổng và link /phat', async () => {
    api.fetchLoanItemByBarcode.mockImplementation(async (code) =>
      code === 'BC-1' ? scanData(1, 'BC-1', 'Clean Code', 11, 55000) : scanData(2, 'BC-2', 'Refactoring'),
    )
    api.returnLoanItems.mockResolvedValue({
      returned: [
        { id: 1, copyBarcode: 'BC-1', book: { id: 1, title: 'Clean Code' }, returnedAt: '2026-12-12T00:00:00Z', condition: 'GOOD' },
        { id: 2, copyBarcode: 'BC-2', book: { id: 2, title: 'Refactoring' }, returnedAt: '2026-12-12T00:00:00Z', condition: 'DAMAGED' },
      ],
      fines: [
        { id: 1, reader, bookTitle: 'Clean Code', amount: 55000, reason: 'OVERDUE', status: 'UNPAID' },
        { id: 2, reader, bookTitle: 'Refactoring', amount: 70000, reason: 'DAMAGED', status: 'UNPAID' },
      ],
    })
    const user = userEvent.setup()
    renderReturn()
    const input = screen.getByPlaceholderText(/Nhập hoặc quét barcode/)
    await user.type(input, 'BC-1{Enter}')
    await screen.findByText('Clean Code')
    await user.type(input, 'BC-2{Enter}')
    await screen.findByText('Refactoring')

    await user.click(screen.getByRole('combobox', { name: 'Tình trạng BC-2' }))
    await user.click(await screen.findByText('Hư hỏng', { selector: '.ant-select-item-option-content' }))
    await user.click(screen.getByRole('button', { name: 'Xác nhận trả' }))
    await waitFor(() =>
      expect(api.returnLoanItems).toHaveBeenCalledWith([
        { loanItemId: 1, condition: 'GOOD' },
        { loanItemId: 2, condition: 'DAMAGED' },
      ]),
    )
    expect(await screen.findByText('Đã nhận trả 2 cuốn sách')).toBeInTheDocument()
    expect(screen.getByText('Khoản phạt phát sinh')).toBeInTheDocument()
    expect(screen.getByText('Trả trễ')).toBeInTheDocument()
    expect(screen.getByText('125.000 đ')).toBeInTheDocument() // tổng
    expect(screen.getByRole('link', { name: /màn hình thu phạt/ })).toHaveAttribute('href', '/phat')

    await user.click(screen.getByRole('button', { name: 'Phiếu trả mới' }))
    expect(screen.getByPlaceholderText(/Nhập hoặc quét barcode/)).toBeInTheDocument()
  })

  it('lỗi khi xác nhận trả: hiện message và giữ danh sách', async () => {
    api.fetchLoanItemByBarcode.mockResolvedValue(scanData(1, 'BC-1', 'Clean Code'))
    api.returnLoanItems.mockRejectedValue({ response: { status: 400, data: { message: 'Lượt mượn đã được trả' } } })
    const user = userEvent.setup()
    renderReturn()
    await user.type(screen.getByPlaceholderText(/Nhập hoặc quét barcode/), 'BC-1{Enter}')
    await screen.findByText('Clean Code')
    await user.click(screen.getByRole('button', { name: 'Xác nhận trả' }))
    expect(await screen.findByText('Lượt mượn đã được trả')).toBeInTheDocument()
    expect(screen.getByText('Clean Code')).toBeInTheDocument()
  })

  it('không có phạt: báo không phát sinh', async () => {
    api.fetchLoanItemByBarcode.mockResolvedValue(scanData(1, 'BC-1', 'Clean Code'))
    api.returnLoanItems.mockResolvedValue({
      returned: [{ id: 1, copyBarcode: 'BC-1', book: { id: 1, title: 'Clean Code' }, returnedAt: '2026-12-12', condition: 'GOOD' }],
      fines: [],
    })
    const user = userEvent.setup()
    renderReturn()
    await user.type(screen.getByPlaceholderText(/Nhập hoặc quét barcode/), 'BC-1{Enter}')
    await screen.findByText('Clean Code')
    await user.click(screen.getByRole('button', { name: 'Xác nhận trả' }))
    expect(await screen.findByText('Không phát sinh khoản phạt nào')).toBeInTheDocument()
  })
})

describe('Xuất Excel phiếu mượn (KAN-128)', () => {
  const renderWith = (permissions) =>
    render(
      <AuthContext.Provider
        value={{ ...defaultAuthValue, ready: true, authenticated: true, user: { id: 'u', username: 'tt', permissions } }}
      >
        <LoanListPage />
      </AuthContext.Provider>,
    )

  it('xuất theo bộ lọc hiện tại với quyền REPORT_VIEW', async () => {
    api.fetchLoans.mockResolvedValue(page([]))
    api.exportLoans.mockResolvedValue({ data: new Blob(['x']), headers: {} })
    URL.createObjectURL = vi.fn(() => 'blob:l')
    URL.revokeObjectURL = vi.fn()
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    const user = userEvent.setup()
    renderWith(['LOAN_CREATE', 'REPORT_VIEW'])
    await user.click(screen.getByRole('switch'))
    await user.click(screen.getByRole('button', { name: /Xuất Excel/ }))
    await waitFor(() => expect(api.exportLoans).toHaveBeenCalledWith({ status: undefined, overdue: true }))
    await waitFor(() => expect(click).toHaveBeenCalled())
    click.mockRestore()
  })

  it('ẩn nút khi thiếu REPORT_VIEW', async () => {
    api.fetchLoans.mockResolvedValue(page([]))
    renderWith(['LOAN_CREATE'])
    await screen.findByText('Không có phiếu mượn nào')
    expect(screen.queryByRole('button', { name: /Xuất Excel/ })).not.toBeInTheDocument()
  })
})
