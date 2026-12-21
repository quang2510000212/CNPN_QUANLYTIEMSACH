import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import dayjs from 'dayjs'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthContext, defaultAuthValue } from '../../auth/AuthContext.js'
import * as api from '../../api/readers.js'
import ReadersPage from './ReadersPage.jsx'

vi.mock('../../api/readers.js')

const future = dayjs().add(1, 'year').format('YYYY-MM-DD')
const readers = [
  {
    id: 1, cardNumber: 'TV0001', fullName: 'Nguyễn Văn A', email: 'a@x.vn', phone: '0901234567',
    type: 'STUDENT', cardExpiry: future, status: 'ACTIVE', activeLoans: 2, unpaidFines: 1,
  },
  {
    id: 2, cardNumber: 'TV0002', fullName: 'Trần Thị B', email: 'b@x.vn', phone: '0912345678',
    type: 'LECTURER', cardExpiry: '2020-01-31', status: 'LOCKED', activeLoans: 0, unpaidFines: 0,
  },
]
const page = (content, totalElements = content.length) => ({ content, page: 0, size: 10, totalElements, totalPages: 1 })

const renderPage = (permissions = ['READER_VIEW', 'READER_MANAGE']) =>
  render(
    <AuthContext.Provider
      value={{ ...defaultAuthValue, ready: true, authenticated: true, user: { id: 'u', username: 'tt', permissions } }}
    >
      <ReadersPage />
    </AuthContext.Provider>,
  )

beforeEach(() => {
  vi.resetAllMocks()
  api.fetchReaders.mockResolvedValue(page(readers))
})

describe('ReadersPage', () => {
  it('hiển thị bảng, gọi API phân trang server, đánh dấu thẻ hết hạn', async () => {
    renderPage()
    expect(await screen.findByText('Nguyễn Văn A')).toBeInTheDocument()
    expect(api.fetchReaders).toHaveBeenCalledWith({
      keyword: undefined, type: undefined, status: undefined, page: 0, size: 10,
    })
    expect(screen.getByText('Giảng viên')).toBeInTheDocument()
    const expired = screen.getByText(/31\/01\/2020/)
    expect(expired).toHaveTextContent('hết hạn')
    expect(expired.closest('.card-expired')).not.toBeNull()
    expect(screen.getByText(dayjs(future).format('DD/MM/YYYY')).closest('.card-expired')).toBeNull()
    expect(screen.getByText('Đã khóa')).toBeInTheDocument()
  })

  it('lọc theo từ khóa gọi lại API về trang 0', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('Trần Thị B')
    await user.type(screen.getByPlaceholderText(/Tìm theo mã thẻ/), 'TV0002{Enter}')
    await waitFor(() =>
      expect(api.fetchReaders).toHaveBeenLastCalledWith(expect.objectContaining({ keyword: 'TV0002', page: 0 })),
    )
  })

  it('hiện lỗi khi tải thất bại và trạng thái rỗng', async () => {
    api.fetchReaders.mockRejectedValueOnce({ response: { data: { message: 'Lỗi máy chủ' } } })
    const { unmount } = renderPage()
    expect(await screen.findByText('Lỗi máy chủ')).toBeInTheDocument()
    unmount()
    api.fetchReaders.mockResolvedValue(page([]))
    renderPage()
    expect(await screen.findByText('Không có độc giả phù hợp')).toBeInTheDocument()
  })

  it('ẩn thao tác ghi khi chỉ có READER_VIEW', async () => {
    renderPage(['READER_VIEW'])
    await screen.findByText('Nguyễn Văn A')
    expect(screen.queryByRole('button', { name: /Thêm độc giả/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Sửa/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Gia hạn/ })).not.toBeInTheDocument()
  })

  it('thêm độc giả validate rồi gọi API với cardExpiry dạng ngày', async () => {
    const user = userEvent.setup()
    api.createReader.mockResolvedValue({ id: 3 })
    renderPage()
    await screen.findByText('Nguyễn Văn A')
    await user.click(screen.getByRole('button', { name: /Thêm độc giả/ }))
    await user.click(await screen.findByRole('button', { name: 'Lưu' }))
    expect(await screen.findByText('Vui lòng nhập họ tên')).toBeInTheDocument()
    expect(api.createReader).not.toHaveBeenCalled()
    await user.type(screen.getByLabelText('Họ tên'), 'Lê Văn C')
    await user.type(screen.getByLabelText('Email'), 'c@x.vn')
    await user.type(screen.getByLabelText('Số điện thoại'), '0987654321')
    await user.click(screen.getByRole('button', { name: 'Lưu' }))
    await waitFor(() =>
      expect(api.createReader).toHaveBeenCalledWith({
        fullName: 'Lê Văn C',
        email: 'c@x.vn',
        phone: '0987654321',
        type: 'STUDENT',
        cardExpiry: dayjs().add(1, 'year').format('YYYY-MM-DD'),
      }),
    )
  })

  it('hiện fieldErrors từ API lên ô email khi sửa', async () => {
    const user = userEvent.setup()
    api.updateReader.mockRejectedValue({
      response: { status: 400, data: { message: 'Dữ liệu không hợp lệ', fieldErrors: [{ field: 'email', message: 'Email đã được sử dụng' }] } },
    })
    renderPage()
    await screen.findByText('Nguyễn Văn A')
    await user.click(screen.getAllByRole('button', { name: /Sửa/ })[0])
    expect(await screen.findByLabelText('Họ tên')).toHaveValue('Nguyễn Văn A')
    await user.click(screen.getByRole('button', { name: 'Lưu' }))
    expect(await screen.findByText('Email đã được sử dụng')).toBeInTheDocument()
    expect(api.updateReader).toHaveBeenCalledWith(1, expect.objectContaining({ email: 'a@x.vn', type: 'STUDENT' }))
  })

  it('gia hạn thẻ gọi API với số tháng', async () => {
    const user = userEvent.setup()
    api.extendReaderCard.mockResolvedValue({})
    renderPage()
    await screen.findByText('Nguyễn Văn A')
    await user.click(screen.getAllByRole('button', { name: /Gia hạn/ })[0])
    const input = await screen.findByLabelText('Số tháng gia hạn')
    expect(input).toHaveValue('12')
    await user.clear(input)
    await user.type(input, '6')
    await user.click(screen.getByRole('button', { name: 'Lưu' }))
    await waitFor(() => expect(api.extendReaderCard).toHaveBeenCalledWith(1, 6))
  })

  it('khóa và mở khóa qua Popconfirm', async () => {
    const user = userEvent.setup()
    api.setReaderLocked.mockResolvedValue({})
    renderPage()
    await screen.findByText('Nguyễn Văn A')
    await user.click(screen.getByRole('button', { name: /^Khóa$|\bKhóa$/ }))
    const pop = (await screen.findByText('Khóa thẻ TV0001?')).closest('.ant-popover')
    await user.click(within(pop).getByRole('button', { name: 'Khóa' }))
    await waitFor(() => expect(api.setReaderLocked).toHaveBeenCalledWith(1, true))

    await user.click(screen.getByRole('button', { name: /Mở khóa/ }))
    const pop2 = (await screen.findByText('Mở khóa thẻ TV0002?')).closest('.ant-popover')
    await user.click(within(pop2).getByRole('button', { name: 'Mở khóa' }))
    await waitFor(() => expect(api.setReaderLocked).toHaveBeenCalledWith(2, false))
  })
})

describe('Xuất Excel độc giả (KAN-128)', () => {
  const stubDownload = () => {
    URL.createObjectURL = vi.fn(() => 'blob:r')
    URL.revokeObjectURL = vi.fn()
    return vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
  }

  it('xuất theo bộ lọc hiện tại, có loading trên nút', async () => {
    const click = stubDownload()
    let resolve
    api.exportReaders.mockReturnValue(new Promise((r) => (resolve = r)))
    const user = userEvent.setup()
    renderPage(['READER_VIEW'])
    await screen.findByText('Nguyễn Văn A')
    await user.type(screen.getByPlaceholderText('Tìm theo mã thẻ, họ tên, email'), 'Nguyễn{Enter}')
    await waitFor(() => expect(api.fetchReaders).toHaveBeenLastCalledWith(expect.objectContaining({ keyword: 'Nguyễn' })))
    const btn = screen.getByRole('button', { name: /Xuất Excel/ })
    await user.click(btn)
    expect(api.exportReaders).toHaveBeenCalledWith({ keyword: 'Nguyễn', type: undefined, status: undefined })
    await waitFor(() => expect(btn).toHaveClass('ant-btn-loading'))
    resolve({ data: new Blob(['x']), headers: { 'content-disposition': 'attachment; filename="dg.xlsx"' } })
    await waitFor(() => expect(click).toHaveBeenCalled())
    click.mockRestore()
  })

  it('ẩn nút khi thiếu READER_VIEW', async () => {
    renderPage([])
    await screen.findByText('Nguyễn Văn A')
    expect(screen.queryByRole('button', { name: /Xuất Excel/ })).not.toBeInTheDocument()
  })
})
