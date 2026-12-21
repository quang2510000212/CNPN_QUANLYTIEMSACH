import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthContext, defaultAuthValue } from '../../auth/AuthContext.js'
import * as api from '../../api/books.js'
import * as catalog from '../../api/catalog.js'
import * as me from '../../api/me.js'
import * as reservations from '../../api/reservations.js'
import AppRoutes from '../../routes/AppRoutes.jsx'
import HomePage from '../home/HomePage.jsx'
import BookDetailPage from './BookDetailPage.jsx'
import SearchPage from './SearchPage.jsx'

vi.mock('../../api/notifications.js')
vi.mock('../../api/books.js', async (importOriginal) => ({
  ...(await importOriginal()),
  fetchBooks: vi.fn(),
  fetchBook: vi.fn(),
  fetchSimilarBooks: vi.fn(),
}))
vi.mock('../../api/catalog.js')
vi.mock('../../api/reservations.js')
vi.mock('../../api/me.js')

const book = (id, title, availableCopies = 2) => ({
  id, isbn: `isbn-${id}`, title, authors: [{ id: 1, name: 'Tô Hoài' }],
  category: { id: 1, name: 'Thiếu nhi' }, publisher: { id: 1, name: 'Kim Đồng' },
  publishYear: 2020, coverUrl: null, totalCopies: 3, availableCopies,
})
const page = (content, totalElements = content.length) => ({ content, page: 0, size: 12, totalElements, totalPages: 1 })

const authFor = (permissions) =>
  permissions
    ? { ...defaultAuthValue, ready: true, authenticated: true, user: { id: 'u', username: 'dg', permissions } }
    : { ...defaultAuthValue, ready: true }

const Where = () => {
  const { pathname, search } = useLocation()
  return <div data-testid="where">{pathname + search}</div>
}

const renderAt = (path, ui, permissions) =>
  render(
    <AuthContext.Provider value={authFor(permissions)}>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route path="/tra-cuu" element={ui} />
          <Route path="/sach/:id" element={ui} />
          <Route path="/" element={ui} />
        </Routes>
        <Where />
      </MemoryRouter>
    </AuthContext.Provider>,
  )

beforeEach(() => {
  vi.resetAllMocks()
  api.fetchBooks.mockResolvedValue(page([book(1, 'Dế Mèn'), book(2, 'Số đỏ', 0)]))
  api.fetchSimilarBooks.mockResolvedValue([book(3, 'Truyện Kiều')])
  me.fetchRecommendations.mockResolvedValue([book(9, 'Đắc Nhân Tâm')])
  catalog.fetchCatalog.mockImplementation(async (r) =>
    r === 'categories' ? [{ id: 1, name: 'Thiếu nhi' }] : [{ id: 1, name: 'Tô Hoài' }],
  )
})

describe('SearchPage (/tra-cuu)', () => {
  it('đọc tham số từ URL query và gọi API', async () => {
    renderAt('/tra-cuu?keyword=de&categoryId=1&yearFrom=2000&available=true&page=2', <SearchPage />)
    expect(await screen.findByText('Dế Mèn')).toBeInTheDocument()
    expect(api.fetchBooks).toHaveBeenCalledWith(
      expect.objectContaining({ keyword: 'de', categoryId: 1, yearFrom: 2000, available: true, page: 1, size: 12 }),
    )
  })

  it('hiện Tag Còn n bản / Hết sách', async () => {
    renderAt('/tra-cuu', <SearchPage />)
    await screen.findByText('Dế Mèn')
    expect(screen.getByText('Còn 2 bản')).toBeInTheDocument()
    expect(screen.getByText('Hết sách')).toBeInTheDocument()
  })

  it('tìm kiếm và lọc ghi lại vào URL, đổi bộ lọc thì bỏ page', async () => {
    const user = userEvent.setup()
    renderAt('/tra-cuu?page=3', <SearchPage />)
    await screen.findByText('Dế Mèn')
    await user.type(screen.getByPlaceholderText(/Tìm theo tên sách/), 'kiều{Enter}')
    await waitFor(() => expect(screen.getByTestId('where')).toHaveTextContent('/tra-cuu?keyword=ki%E1%BB%81u'))
    await user.click(screen.getByRole('checkbox', { name: 'Chỉ còn sách' }))
    await waitFor(() => expect(screen.getByTestId('where').textContent).toContain('available=true'))
    expect(screen.getByTestId('where').textContent).not.toContain('page=')
  })

  it('hiện trạng thái rỗng và lỗi', async () => {
    api.fetchBooks.mockResolvedValueOnce(page([]))
    const { unmount } = renderAt('/tra-cuu', <SearchPage />)
    expect(await screen.findByText('Không tìm thấy sách phù hợp')).toBeInTheDocument()
    unmount()
    api.fetchBooks.mockRejectedValue({ response: { data: { message: 'Lỗi máy chủ' } } })
    renderAt('/tra-cuu', <SearchPage />)
    expect(await screen.findByText('Lỗi máy chủ')).toBeInTheDocument()
  })
})

describe('BookDetailPage (/sach/:id)', () => {
  beforeEach(() => {
    api.fetchBook.mockResolvedValue({ ...book(2, 'Số đỏ', 0), description: 'Tiểu thuyết trào phúng', price: 85000 })
  })

  it('hiện thông tin, mô tả và sách tương tự', async () => {
    renderAt('/sach/2', <BookDetailPage />)
    expect(await screen.findByRole('heading', { name: 'Số đỏ' })).toBeInTheDocument()
    expect(screen.getByText('Tiểu thuyết trào phúng')).toBeInTheDocument()
    expect(await screen.findByText('Sách tương tự')).toBeInTheDocument()
    expect(screen.getByText('Truyện Kiều')).toBeInTheDocument()
    expect(api.fetchSimilarBooks).toHaveBeenCalledWith('2', 6)
  })

  it('ẩn mục sách tương tự khi API lỗi', async () => {
    api.fetchSimilarBooks.mockRejectedValue(new Error('boom'))
    renderAt('/sach/2', <BookDetailPage />)
    await screen.findByRole('heading', { name: 'Số đỏ' })
    expect(screen.queryByText('Sách tương tự')).not.toBeInTheDocument()
  })

  it('khách không thấy nút Đặt trước', async () => {
    renderAt('/sach/2', <BookDetailPage />)
    await screen.findByRole('heading', { name: 'Số đỏ' })
    expect(screen.queryByRole('button', { name: 'Đặt trước' })).not.toBeInTheDocument()
  })

  it('độc giả có RESERVATION_OWN và sách hết thì đặt trước được', async () => {
    const user = userEvent.setup()
    reservations.createReservation.mockResolvedValue({ id: 1 })
    renderAt('/sach/2', <BookDetailPage />, ['BOOK_VIEW', 'RESERVATION_OWN'])
    await user.click(await screen.findByRole('button', { name: 'Đặt trước' }))
    await waitFor(() => expect(reservations.createReservation).toHaveBeenCalledWith(2))
    await waitFor(() => expect(screen.getByRole('button', { name: /Đã đặt trước/ })).toBeDisabled())
  })

  it('hiện lỗi từ API khi đặt trước thất bại', async () => {
    const user = userEvent.setup()
    reservations.createReservation.mockRejectedValue({
      response: { status: 400, data: { message: 'Bạn đã đặt trước sách này' } },
    })
    renderAt('/sach/2', <BookDetailPage />, ['RESERVATION_OWN'])
    await user.click(await screen.findByRole('button', { name: 'Đặt trước' }))
    expect(await screen.findByText('Bạn đã đặt trước sách này')).toBeInTheDocument()
  })

  it('ẩn nút Đặt trước khi sách còn bản', async () => {
    api.fetchBook.mockResolvedValue({ ...book(1, 'Dế Mèn', 2), description: '' })
    renderAt('/sach/1', <BookDetailPage />, ['RESERVATION_OWN'])
    await screen.findByRole('heading', { name: 'Dế Mèn' })
    expect(screen.queryByRole('button', { name: 'Đặt trước' })).not.toBeInTheDocument()
  })

  it('id không phải số hoặc API trả 404 thì hiện 404', async () => {
    const { unmount } = renderAt('/sach/abc', <BookDetailPage />)
    expect(screen.getByText('Trang bạn tìm không tồn tại.')).toBeInTheDocument()
    expect(api.fetchBook).not.toHaveBeenCalled()
    unmount()
    api.fetchBook.mockRejectedValue({ response: { status: 404, data: {} } })
    renderAt('/sach/99', <BookDetailPage />)
    expect(await screen.findByText('Trang bạn tìm không tồn tại.')).toBeInTheDocument()
  })
})

describe('HomePage', () => {
  it('lấy 8 sách mới nhất và chuyển ô tìm kiếm sang /tra-cuu', async () => {
    const user = userEvent.setup()
    renderAt('/', <HomePage />)
    expect(await screen.findByText('Dế Mèn')).toBeInTheDocument()
    expect(api.fetchBooks).toHaveBeenCalledWith({ page: 0, size: 8, sort: 'createdAt,desc' })
    await user.type(screen.getByPlaceholderText(/Tìm theo tên sách/), 'kim đồng{Enter}')
    await waitFor(() => expect(screen.getByTestId('where').textContent).toContain('/tra-cuu?keyword='))
  })
})

describe('Gợi ý cho bạn trên trang chủ (KAN-138)', () => {
  it('đăng nhập: hiện khối Gợi ý với limit=8', async () => {
    renderAt('/', <HomePage />, ['BOOK_VIEW'])
    expect(await screen.findByText('Gợi ý cho bạn')).toBeInTheDocument()
    expect(screen.getByText('Đắc Nhân Tâm')).toBeInTheDocument()
    expect(me.fetchRecommendations).toHaveBeenCalledWith(8)
  })

  it('khách: không gọi API và không có khối', async () => {
    renderAt('/', <HomePage />)
    await screen.findByText('Dế Mèn')
    expect(screen.queryByText('Gợi ý cho bạn')).not.toBeInTheDocument()
    expect(me.fetchRecommendations).not.toHaveBeenCalled()
  })

  it('ẩn khối khi API lỗi hoặc rỗng', async () => {
    me.fetchRecommendations.mockRejectedValue(new Error('boom'))
    const { unmount } = renderAt('/', <HomePage />, ['BOOK_VIEW'])
    await screen.findByText('Dế Mèn')
    await waitFor(() => expect(me.fetchRecommendations).toHaveBeenCalled())
    expect(screen.queryByText('Gợi ý cho bạn')).not.toBeInTheDocument()
    unmount()
    me.fetchRecommendations.mockResolvedValue([])
    renderAt('/', <HomePage />, ['BOOK_VIEW'])
    await screen.findByText('Dế Mèn')
    expect(screen.queryByText('Gợi ý cho bạn')).not.toBeInTheDocument()
  })
})

describe('Định tuyến /sach và /sach/:id', () => {
  const at = (path) =>
    render(
      <AuthContext.Provider value={authFor(['BOOK_VIEW', 'BOOK_MANAGE'])}>
        <MemoryRouter initialEntries={[path]}>
          <AppRoutes />
        </MemoryRouter>
      </AuthContext.Provider>,
    )

  it('/sach là trang quản lý, /sach/5 là chi tiết công khai', async () => {
    api.fetchBook.mockResolvedValue({ ...book(5, 'Sách năm'), description: '' })
    const { unmount } = at('/sach')
    expect(await screen.findByRole('heading', { name: 'Quản lý sách' })).toBeInTheDocument()
    unmount()
    at('/sach/5')
    expect(await screen.findByRole('heading', { name: 'Sách năm' })).toBeInTheDocument()
    expect(screen.queryByRole('heading', { name: 'Quản lý sách' })).not.toBeInTheDocument()
  })
})
