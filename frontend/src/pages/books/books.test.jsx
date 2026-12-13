import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthContext, defaultAuthValue } from '../../auth/AuthContext.js'
import * as api from '../../api/books.js'
import * as catalog from '../../api/catalog.js'
import BooksPage from './BooksPage.jsx'
import { validateCover } from './coverValidation.js'

vi.mock('../../api/books.js', async (importOriginal) => {
  const actual = await importOriginal()
  return {
    ...actual,
    fetchBooks: vi.fn(),
    fetchBook: vi.fn(),
    createBook: vi.fn(),
    updateBook: vi.fn(),
    deleteBook: vi.fn(),
    uploadCover: vi.fn(),
    fetchCopies: vi.fn(),
    createCopy: vi.fn(),
    updateCopy: vi.fn(),
    deleteCopy: vi.fn(),
    importBooks: vi.fn(),
    downloadImportTemplate: vi.fn(),
    exportBooks: vi.fn(),
  }
})
vi.mock('../../api/catalog.js')

const books = [
  {
    id: 1, isbn: '978-1', title: 'Dế Mèn phiêu lưu ký', authors: [{ id: 1, name: 'Tô Hoài' }],
    category: { id: 1, name: 'Thiếu nhi' }, publisher: { id: 1, name: 'Kim Đồng' },
    publishYear: 2020, coverUrl: null, totalCopies: 3, availableCopies: 2,
  },
  {
    id: 2, isbn: '978-2', title: 'Số đỏ', authors: [{ id: 2, name: 'Vũ Trọng Phụng' }],
    category: { id: 2, name: 'Văn học' }, publisher: { id: 2, name: 'Văn học' },
    publishYear: 2018, coverUrl: null, totalCopies: 1, availableCopies: 0,
  },
]
const page = (content, totalElements = content.length) => ({ content, page: 0, size: 10, totalElements, totalPages: 1 })

const authFor = (permissions) => ({
  ...defaultAuthValue,
  ready: true,
  authenticated: true,
  user: { id: 'u', username: 'tt', permissions },
})
const renderPage = (permissions = ['BOOK_VIEW', 'BOOK_MANAGE']) =>
  render(
    <AuthContext.Provider value={authFor(permissions)}>
      <BooksPage />
    </AuthContext.Provider>,
  )

beforeEach(() => {
  vi.resetAllMocks()
  api.fetchBooks.mockResolvedValue(page(books))
  api.fetchBook.mockResolvedValue({ ...books[0], description: 'Mô tả', price: 50000 })
  catalog.fetchCatalog.mockImplementation(async (resource) => ({
    categories: [{ id: 1, name: 'Thiếu nhi' }, { id: 2, name: 'Văn học' }],
    authors: [{ id: 1, name: 'Tô Hoài' }, { id: 2, name: 'Vũ Trọng Phụng' }],
    publishers: [{ id: 1, name: 'Kim Đồng' }],
  })[resource])
})

describe('BooksPage', () => {
  it('hiển thị bảng sách và gọi API phân trang server', async () => {
    renderPage()
    expect(await screen.findByText('Dế Mèn phiêu lưu ký')).toBeInTheDocument()
    expect(screen.getByText('Tô Hoài')).toBeInTheDocument()
    expect(screen.getByText('2/3')).toBeInTheDocument()
    expect(api.fetchBooks).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 10, keyword: undefined, available: undefined }),
    )
  })

  it('tìm kiếm và lọc chỉ còn sách gọi lại API về trang 0', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('Số đỏ')
    await user.type(screen.getByPlaceholderText(/Tìm theo tên sách/), 'dế mèn{Enter}')
    await waitFor(() =>
      expect(api.fetchBooks).toHaveBeenLastCalledWith(expect.objectContaining({ keyword: 'dế mèn', page: 0 })),
    )
    await user.click(screen.getByRole('checkbox', { name: 'Chỉ còn sách' }))
    await waitFor(() =>
      expect(api.fetchBooks).toHaveBeenLastCalledWith(
        expect.objectContaining({ keyword: 'dế mèn', available: true }),
      ),
    )
  })

  it('hiện thông báo lỗi khi tải thất bại', async () => {
    api.fetchBooks.mockRejectedValue({ response: { data: { message: 'Lỗi máy chủ' } } })
    renderPage()
    expect(await screen.findByText('Lỗi máy chủ')).toBeInTheDocument()
  })

  it('ẩn nút thêm/sửa/xóa khi không có BOOK_MANAGE', async () => {
    renderPage(['BOOK_VIEW'])
    await screen.findByText('Số đỏ')
    expect(screen.queryByRole('button', { name: /Thêm sách/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Sửa/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Xóa/ })).not.toBeInTheDocument()
  })

  it('xóa bị 409 hiện thông báo còn bản đang mượn', async () => {
    const user = userEvent.setup()
    api.deleteBook.mockRejectedValue({ response: { status: 409, data: { message: 'x' } } })
    renderPage()
    await screen.findByText('Số đỏ')
    await user.click(screen.getAllByRole('button', { name: /Xóa/ })[0])
    await user.click(await screen.findByRole('button', { name: 'Xóa', exact: true }))
    expect(await screen.findByText(/còn bản sao đang được mượn/)).toBeInTheDocument()
    expect(api.deleteBook).toHaveBeenCalledWith(1)
  })

  it('form thêm sách validate trường bắt buộc và không gọi API', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('Số đỏ')
    await user.click(screen.getByRole('button', { name: /Thêm sách/ }))
    await user.click(await screen.findByRole('button', { name: 'Lưu' }))
    expect(await screen.findByText('Vui lòng nhập ISBN')).toBeInTheDocument()
    expect(screen.getByText('Chọn ít nhất một tác giả')).toBeInTheDocument()
    expect(api.createBook).not.toHaveBeenCalled()
  })

  it('sửa sách nạp chi tiết, lưu gọi PUT và hiện fieldErrors', async () => {
    const user = userEvent.setup()
    api.updateBook.mockRejectedValue({
      response: { status: 409, data: { message: 'ISBN đã tồn tại', fieldErrors: [{ field: 'isbn', message: 'ISBN đã tồn tại' }] } },
    })
    renderPage()
    await screen.findByText('Số đỏ')
    await user.click(screen.getAllByRole('button', { name: /Sửa/ })[0])
    const isbn = await screen.findByLabelText('ISBN')
    expect(isbn).toHaveValue('978-1')
    expect(api.fetchBook).toHaveBeenCalledWith(1)
    await user.click(screen.getByRole('button', { name: 'Lưu' }))
    await waitFor(() =>
      expect(api.updateBook).toHaveBeenCalledWith(
        1,
        expect.objectContaining({
          isbn: '978-1', title: 'Dế Mèn phiêu lưu ký', authorIds: [1], categoryId: 1, publisherId: 1,
          publishYear: 2020, price: 50000, description: 'Mô tả',
        }),
      ),
    )
    expect(await screen.findAllByText('ISBN đã tồn tại')).not.toHaveLength(0)
  })

  it('chọn ảnh bìa hợp lệ rồi lưu thì gọi uploadCover', async () => {
    const user = userEvent.setup()
    api.updateBook.mockResolvedValue({ id: 1 })
    api.uploadCover.mockResolvedValue({ coverUrl: '/api/files/covers/a.png' })
    const { baseElement } = renderPage()
    await screen.findByText('Số đỏ')
    await user.click(screen.getAllByRole('button', { name: /Sửa/ })[0])
    await screen.findByLabelText('ISBN')
    const file = new File(['x'], 'bia.png', { type: 'image/png' })
    await user.upload(baseElement.querySelector('input[type="file"]'), file)
    await user.click(screen.getByRole('button', { name: 'Lưu' }))
    await waitFor(() => expect(api.uploadCover).toHaveBeenCalledWith(1, file))
  })
})

describe('validateCover', () => {
  it('chấp nhận jpg/png ≤ 2MB, từ chối định dạng khác hoặc quá lớn', () => {
    expect(validateCover({ type: 'image/png', size: 1000 })).toBeNull()
    expect(validateCover({ type: 'image/jpeg', size: 2 * 1024 * 1024 })).toBeNull()
    expect(validateCover({ type: 'image/gif', size: 1000 })).toMatch(/JPG hoặc PNG/)
    expect(validateCover({ type: 'image/png', size: 2 * 1024 * 1024 + 1 })).toMatch(/2MB/)
  })
})

describe('Bản sao của đầu sách', () => {
  const copies = [
    { id: 10, bookId: 1, barcode: 'BC-001', shelfLocation: 'A1-01', status: 'AVAILABLE' },
    { id: 11, bookId: 1, barcode: 'BC-002', shelfLocation: 'A1-02', status: 'BORROWED' },
  ]
  const openCopies = async (user) => {
    renderPage()
    await screen.findByText('Số đỏ')
    await user.click(screen.getAllByRole('button', { name: /Bản sao/ })[0])
    return screen.findByText('BC-001')
  }
  beforeEach(() => {
    api.fetchCopies.mockResolvedValue(copies)
  })

  it('mở Drawer hiện barcode, vị trí kệ và Tag trạng thái', async () => {
    const user = userEvent.setup()
    await openCopies(user)
    expect(api.fetchCopies).toHaveBeenCalledWith(1)
    expect(screen.getByText('A1-02')).toBeInTheDocument()
    expect(screen.getByText('Sẵn sàng')).toBeInTheDocument()
    expect(screen.getByText('Đang mượn')).toBeInTheDocument()
  })

  it('thêm bản sao gọi API và báo lỗi trùng barcode lên ô Form', async () => {
    const user = userEvent.setup()
    api.createCopy.mockRejectedValueOnce({
      response: { status: 409, data: { message: 'Barcode đã tồn tại', fieldErrors: [{ field: 'barcode', message: 'Barcode đã tồn tại' }] } },
    })
    await openCopies(user)
    await user.click(screen.getByRole('button', { name: /Thêm bản sao/ }))
    await user.type(await screen.findByLabelText('Barcode'), 'BC-001')
    await user.type(screen.getByLabelText('Vị trí kệ'), 'B2')
    await user.click(screen.getByRole('button', { name: 'Lưu' }))
    await waitFor(() => expect(api.createCopy).toHaveBeenCalledWith(1, { barcode: 'BC-001', shelfLocation: 'B2' }))
    expect(await screen.findAllByText('Barcode đã tồn tại')).not.toHaveLength(0)
  })

  it('sửa bản sao đang mượn: không cho chọn trạng thái, giữ BORROWED', async () => {
    const user = userEvent.setup()
    api.updateCopy.mockResolvedValue({})
    await openCopies(user)
    const dialogTrigger = screen.getAllByRole('button', { name: /Sửa/ })
    await user.click(dialogTrigger[dialogTrigger.length - 1]) // BC-002 đang mượn
    const dialog = (await screen.findByText('Sửa bản sao BC-002')).closest('.ant-modal-container')
    expect(within(dialog).getByRole('combobox')).toBeDisabled()
    const shelf = within(dialog).getByLabelText('Vị trí kệ')
    await user.clear(shelf)
    await user.type(shelf, 'C3')
    await user.click(within(dialog).getByRole('button', { name: 'Lưu' }))
    await waitFor(() => expect(api.updateCopy).toHaveBeenCalledWith(11, { shelfLocation: 'C3', status: 'BORROWED' }))
  })

  it('xóa bản sao bị 409 hiện thông báo đang được mượn', async () => {
    const user = userEvent.setup()
    api.deleteCopy.mockRejectedValue({ response: { status: 409, data: {} } })
    await openCopies(user)
    const del = screen.getAllByRole('button', { name: /Xóa/ })
    await user.click(del[del.length - 1])
    await user.click(await screen.findByRole('button', { name: 'Xóa', exact: true }))
    expect(await screen.findByText('Không xóa được: bản sao đang được mượn')).toBeInTheDocument()
  })
})

describe('Import sách từ Excel (KAN-126)', () => {
  const xlsx = (name = 'sach.xlsx', size = 10) => {
    return new File([new Uint8Array(size)], name)
  }
  const openModal = async (user) => {
    renderPage(['BOOK_VIEW', 'BOOK_IMPORT'])
    await user.click(await screen.findByRole('button', { name: /Import Excel/ }))
    return document.querySelector('.ant-upload input[type=file]')
  }

  it('ẩn nút khi thiếu quyền BOOK_IMPORT', async () => {
    renderPage(['BOOK_VIEW'])
    await screen.findByText('Số đỏ')
    expect(screen.queryByRole('button', { name: /Import Excel/ })).not.toBeInTheDocument()
  })

  it('từ chối file sai định dạng và file quá 5MB', async () => {
    const user = userEvent.setup({ applyAccept: false })
    const input = await openModal(user)
    await user.upload(input, xlsx('a.csv'))
    expect(await screen.findByText('Chỉ nhận file .xlsx')).toBeInTheDocument()
    await user.upload(document.querySelector('.ant-upload input[type=file]'), xlsx('big.xlsx', 6 * 1024 * 1024))
    expect(await screen.findByText('File vượt quá 5MB')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Import' })).toBeDisabled()
  })

  it('import không skipErrors có lỗi: báo chưa nhập dòng nào + bảng lỗi', async () => {
    api.importBooks.mockResolvedValue({ imported: 0, skipped: 2, errors: [{ row: 3, message: 'ISBN trùng' }, { row: 5, message: 'Thiếu tên' }] })
    const user = userEvent.setup()
    const input = await openModal(user)
    await user.upload(input, xlsx())
    await user.click(screen.getByRole('button', { name: 'Import' }))
    expect(await screen.findByText('Chưa nhập dòng nào, sửa file rồi thử lại')).toBeInTheDocument()
    expect(screen.getByText('ISBN trùng')).toBeInTheDocument()
    expect(api.importBooks).toHaveBeenCalledWith(expect.any(File), false)
  })

  it('import với skipErrors: hiện số nhập/bỏ qua và tải lại danh sách', async () => {
    api.importBooks.mockResolvedValue({ imported: 4, skipped: 1, errors: [{ row: 7, message: 'Năm XB sai' }] })
    const user = userEvent.setup()
    const input = await openModal(user)
    await user.upload(input, xlsx())
    await user.click(screen.getByRole('checkbox', { name: 'Bỏ qua dòng lỗi' }))
    const before = api.fetchBooks.mock.calls.length
    await user.click(screen.getByRole('button', { name: 'Import' }))
    expect(await screen.findByText('Đã nhập 4 dòng, bỏ qua 1 dòng')).toBeInTheDocument()
    expect(screen.getByText('Năm XB sai')).toBeInTheDocument()
    expect(api.importBooks).toHaveBeenCalledWith(expect.any(File), true)
    await waitFor(() => expect(api.fetchBooks.mock.calls.length).toBeGreaterThan(before))
  })

  it('tải file mẫu', async () => {
    api.downloadImportTemplate.mockResolvedValue({ data: new Blob(['x']), headers: {} })
    URL.createObjectURL = vi.fn(() => 'blob:t')
    URL.revokeObjectURL = vi.fn()
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    const user = userEvent.setup()
    await openModal(user)
    await user.click(screen.getByRole('button', { name: /Tải file mẫu/ }))
    await waitFor(() => expect(click).toHaveBeenCalled())
    click.mockRestore()
  })
})

describe('Xuất Excel sách (KAN-128)', () => {
  it('xuất theo bộ lọc hiện tại, ẩn khi thiếu BOOK_IMPORT', async () => {
    api.exportBooks.mockResolvedValue({ data: new Blob(['x']), headers: {} })
    URL.createObjectURL = vi.fn(() => 'blob:b')
    URL.revokeObjectURL = vi.fn()
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    const user = userEvent.setup()
    renderPage(['BOOK_VIEW', 'BOOK_IMPORT'])
    await screen.findByText('Số đỏ')
    await user.click(screen.getByRole('checkbox', { name: 'Chỉ còn sách' }))
    await user.click(screen.getByRole('button', { name: /Xuất Excel/ }))
    await waitFor(() =>
      expect(api.exportBooks).toHaveBeenCalledWith({
        keyword: undefined, categoryId: undefined, authorId: undefined, publisherId: undefined,
        yearFrom: undefined, yearTo: undefined, available: true,
      }),
    )
    await waitFor(() => expect(click).toHaveBeenCalled())
    click.mockRestore()
  })

  it('không có nút khi thiếu quyền', async () => {
    renderPage(['BOOK_VIEW'])
    await screen.findByText('Số đỏ')
    expect(screen.queryByRole('button', { name: /Xuất Excel/ })).not.toBeInTheDocument()
  })
})
