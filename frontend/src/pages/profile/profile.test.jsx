import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as api from '../../api/me.js'
import * as resApi from '../../api/reservations.js'
import { AuthContext, defaultAuthValue } from '../../auth/AuthContext.js'
import AppRoutes from '../../routes/AppRoutes.jsx'
import ProfilePage from './ProfilePage.jsx'

vi.mock('../../api/notifications.js')
vi.mock('../../api/me.js')
vi.mock('../../api/reservations.js')

const profile = {
  id: 7, cardNumber: 'DG000123', fullName: 'Nguyễn Văn A', email: 'a@x.vn', phone: '',
  type: 'STUDENT', cardExpiry: '2027-12-14', status: 'ACTIVE',
}

beforeEach(() => {
  vi.resetAllMocks()
  api.fetchRecommendations.mockResolvedValue([])
  api.fetchMyProfile.mockResolvedValue(profile)
})

describe('ProfilePage', () => {
  it('hiển thị thông tin thẻ và nhắc hoàn thiện khi thiếu số điện thoại', async () => {
    render(<ProfilePage />)
    expect(await screen.findByText('DG000123')).toBeInTheDocument()
    expect(screen.getByText('Sinh viên')).toBeInTheDocument()
    expect(screen.getByText('14/12/2027')).toBeInTheDocument()
    expect(screen.getByText('Đang hoạt động')).toBeInTheDocument()
    expect(screen.getByText('Hồ sơ của bạn chưa có số điện thoại')).toBeInTheDocument()
  })

  it('không nhắc khi đã có số điện thoại', async () => {
    api.fetchMyProfile.mockResolvedValue({ ...profile, phone: '0901234567' })
    render(<ProfilePage />)
    expect(await screen.findByText('DG000123')).toBeInTheDocument()
    expect(screen.queryByText('Hồ sơ của bạn chưa có số điện thoại')).not.toBeInTheDocument()
  })

  it('validate rồi lưu gọi PUT /api/me/profile', async () => {
    const user = userEvent.setup()
    api.updateMyProfile.mockResolvedValue({ ...profile, phone: '0901234567' })
    render(<ProfilePage />)
    await screen.findByText('DG000123')
    await user.click(screen.getByRole('button', { name: 'Lưu hồ sơ' }))
    expect(await screen.findByText('Vui lòng nhập số điện thoại')).toBeInTheDocument()
    expect(api.updateMyProfile).not.toHaveBeenCalled()

    await user.type(screen.getByLabelText('Số điện thoại'), '0901234567')
    await user.click(screen.getByRole('button', { name: 'Lưu hồ sơ' }))
    await waitFor(() =>
      expect(api.updateMyProfile).toHaveBeenCalledWith({ fullName: 'Nguyễn Văn A', phone: '0901234567' }),
    )
    await waitFor(() =>
      expect(screen.queryByText('Hồ sơ của bạn chưa có số điện thoại')).not.toBeInTheDocument(),
    )
  })

  it('404: báo không có hồ sơ độc giả', async () => {
    api.fetchMyProfile.mockRejectedValue({ response: { status: 404 } })
    render(<ProfilePage />)
    expect(await screen.findByText('Tài khoản của bạn không có hồ sơ độc giả.')).toBeInTheDocument()
  })
})

describe('Nút Đăng ký và menu Cá nhân', () => {
  const renderApp = (auth) =>
    render(
      <AuthContext.Provider value={auth}>
        <MemoryRouter initialEntries={['/']}>
          <AppRoutes />
        </MemoryRouter>
      </AuthContext.Provider>,
    )

  it('Khách: nút Đăng ký gọi register', async () => {
    const register = vi.fn()
    renderApp({ ...defaultAuthValue, ready: true, register })
    await userEvent.setup().click(screen.getByRole('button', { name: /Đăng ký/ }))
    expect(register).toHaveBeenCalled()
  })

  it('đã đăng nhập: không còn nút Đăng ký', () => {
    renderApp({ ...defaultAuthValue, ready: true, authenticated: true, user: { id: '1', permissions: [] } })
    expect(screen.queryByRole('button', { name: /Đăng ký/ })).not.toBeInTheDocument()
  })

  it('menu Cá nhân chỉ hiện khi có readerId', () => {
    const base = { ...defaultAuthValue, ready: true, authenticated: true }
    const { unmount } = renderApp({ ...base, user: { id: '1', permissions: [], readerId: 7 } })
    expect(screen.getByRole('menuitem', { name: /Cá nhân/ })).toBeInTheDocument()
    unmount()
    renderApp({ ...base, user: { id: '1', permissions: [], readerId: null } })
    expect(screen.queryByRole('menuitem', { name: /Cá nhân/ })).not.toBeInTheDocument()
  })
})

describe('Tab sách đang mượn, lịch sử, phạt', () => {
  const loans = [
    {
      loanItemId: 11, loanId: 5, book: { id: 1, title: 'Clean Code', coverUrl: null }, copyBarcode: 'BC-001',
      borrowedAt: '2026-12-01T08:00:00Z', dueDate: '2026-12-15', returnedAt: null,
      daysLeft: 3, overdue: false, renewCount: 0, canRenew: true,
    },
    {
      loanItemId: 12, loanId: 5, book: { id: 2, title: 'Refactoring', coverUrl: null }, copyBarcode: 'BC-002',
      borrowedAt: '2026-11-01T08:00:00Z', dueDate: '2026-11-15', returnedAt: null,
      daysLeft: -27, overdue: true, renewCount: 1, canRenew: false,
    },
  ]
  const fines = [
    { id: 1, bookTitle: 'Refactoring', amount: 135000, reason: 'OVERDUE', status: 'UNPAID', createdAt: '2026-12-10T00:00:00Z' },
    { id: 2, bookTitle: 'Clean Code', amount: 50000, reason: 'DAMAGED', status: 'UNPAID', createdAt: '2026-12-11T00:00:00Z' },
    { id: 3, bookTitle: 'Dune', amount: 20000, reason: 'LOST', status: 'PAID', createdAt: '2026-11-01T00:00:00Z' },
  ]

  it('tab Sách đang mượn: gọi status=ACTIVE, hiện còn n ngày và quá hạn n ngày', async () => {
    api.fetchMyLoans.mockResolvedValue(loans)
    render(<ProfilePage />)
    await userEvent.setup().click(screen.getByRole('tab', { name: 'Sách đang mượn' }))
    expect(await screen.findByText('Clean Code')).toBeInTheDocument()
    expect(api.fetchMyLoans).toHaveBeenCalledWith('ACTIVE')
    expect(screen.getByText('BC-001')).toBeInTheDocument()
    expect(screen.getByText('15/12/2026')).toBeInTheDocument()
    expect(screen.getByText('Còn 3 ngày')).toBeInTheDocument()
    expect(screen.getByText('Quá hạn 27 ngày')).toBeInTheDocument()
  })

  it('tab Sách đang mượn: trạng thái rỗng và lỗi', async () => {
    api.fetchMyLoans.mockResolvedValueOnce([])
    const user = userEvent.setup()
    render(<ProfilePage />)
    await user.click(screen.getByRole('tab', { name: 'Sách đang mượn' }))
    expect(await screen.findByText('Bạn chưa mượn cuốn sách nào')).toBeInTheDocument()
  })

  it('tab Sách đang mượn: hiện message lỗi API', async () => {
    api.fetchMyLoans.mockRejectedValue({ response: { data: { message: 'Máy chủ bận' } } })
    render(<ProfilePage />)
    await userEvent.setup().click(screen.getByRole('tab', { name: 'Sách đang mượn' }))
    expect(await screen.findByText('Máy chủ bận')).toBeInTheDocument()
  })

  it('tab Lịch sử: gọi status=RETURNED', async () => {
    api.fetchMyLoans.mockResolvedValue([{ ...loans[0], returnedAt: '2026-12-09T08:00:00Z', overdue: false }])
    render(<ProfilePage />)
    await userEvent.setup().click(screen.getByRole('tab', { name: 'Lịch sử' }))
    expect(await screen.findByText('Clean Code')).toBeInTheDocument()
    expect(api.fetchMyLoans).toHaveBeenCalledWith('RETURNED')
    expect(screen.getByText('09/12/2026')).toBeInTheDocument()
  })

  it('tab Phạt: liệt kê khoản phạt và tổng chưa đóng', async () => {
    api.fetchMyFines.mockResolvedValue(fines)
    render(<ProfilePage />)
    await userEvent.setup().click(screen.getByRole('tab', { name: 'Phạt' }))
    expect(await screen.findByText('Trả trễ')).toBeInTheDocument()
    expect(screen.getByText('Hư hỏng')).toBeInTheDocument()
    expect(screen.getByText('Làm mất')).toBeInTheDocument()
    expect(screen.getByText('135.000 đ')).toBeInTheDocument()
    expect(screen.getByText('185.000 đ')).toBeInTheDocument() // tổng chưa đóng
    expect(screen.getByText('Đã đóng')).toBeInTheDocument()
  })

  it('Gia hạn: chỉ bật khi canRenew, xác nhận rồi POST và cập nhật dòng', async () => {
    api.fetchMyLoans.mockResolvedValue(loans)
    api.renewMyLoan.mockResolvedValue({ ...loans[0], dueDate: '2026-12-29', daysLeft: 17, renewCount: 1, canRenew: false })
    const user = userEvent.setup()
    render(<ProfilePage />)
    await user.click(screen.getByRole('tab', { name: 'Sách đang mượn' }))
    await screen.findByText('Clean Code')
    const buttons = screen.getAllByRole('button', { name: /Gia hạn/ })
    expect(buttons[0]).toBeEnabled()
    expect(buttons[1]).toBeDisabled()

    await user.click(buttons[0])
    await user.click(document.querySelector('.ant-popconfirm .ant-btn-primary'))
    await waitFor(() => expect(api.renewMyLoan).toHaveBeenCalledWith(11))
    expect(await screen.findByText('Còn 17 ngày')).toBeInTheDocument()
    expect(screen.getByText('29/12/2026')).toBeInTheDocument()
    await waitFor(() => expect(screen.getAllByRole('button', { name: /Gia hạn/ }).every((b) => b.disabled)).toBe(true))
  })

  it('Gia hạn lỗi 400: hiện message của API và giữ nguyên dòng', async () => {
    api.fetchMyLoans.mockResolvedValue([loans[0]])
    api.renewMyLoan.mockRejectedValue({ response: { status: 400, data: { message: 'Sách đang có người đặt trước' } } })
    const user = userEvent.setup()
    render(<ProfilePage />)
    await user.click(screen.getByRole('tab', { name: 'Sách đang mượn' }))
    await screen.findByText('Clean Code')
    await user.click(screen.getByRole('button', { name: /Gia hạn/ }))
    const confirm = document.querySelector('.ant-popconfirm .ant-btn-primary')
    await user.click(confirm)
    expect(await screen.findByText('Sách đang có người đặt trước')).toBeInTheDocument()
    expect(screen.getByText('Còn 3 ngày')).toBeInTheDocument()
  })
})

describe('Tab Đặt trước', () => {
  const reservations = [
    { id: 1, book: { id: 1, title: 'Clean Code' }, status: 'WAITING', queuePosition: 3, createdAt: '2026-12-10T00:00:00Z', holdUntil: null },
    { id: 2, book: { id: 2, title: 'Refactoring' }, status: 'READY', queuePosition: 1, createdAt: '2026-12-08T00:00:00Z', holdUntil: '2026-12-15' },
    { id: 3, book: { id: 3, title: 'Dune' }, status: 'EXPIRED', queuePosition: 0, createdAt: '2026-11-01T00:00:00Z', holdUntil: '2026-11-05' },
  ]

  it('liệt kê, hiện vị trí hàng đợi, Tag trạng thái và hạn nhận sách', async () => {
    resApi.fetchMyReservations.mockResolvedValue(reservations)
    render(<ProfilePage />)
    await userEvent.setup().click(screen.getByRole('tab', { name: 'Đặt trước' }))
    expect(await screen.findByText('Clean Code')).toBeInTheDocument()
    expect(screen.getByText('#3')).toBeInTheDocument()
    expect(screen.getByText('Đang chờ')).toBeInTheDocument()
    expect(screen.getByText('Sẵn sàng – nhận trước 15/12/2026')).toBeInTheDocument()
    expect(screen.getByText('Hết hạn')).toBeInTheDocument()
    expect(screen.getAllByRole('button', { name: 'Hủy' })).toHaveLength(2) // chỉ WAITING và READY
  })

  it('Hủy: xác nhận rồi DELETE và đổi trạng thái thành Đã hủy', async () => {
    resApi.fetchMyReservations.mockResolvedValue(reservations)
    resApi.cancelReservation.mockResolvedValue(undefined)
    const user = userEvent.setup()
    render(<ProfilePage />)
    await user.click(screen.getByRole('tab', { name: 'Đặt trước' }))
    await screen.findByText('Clean Code')
    await user.click(screen.getAllByRole('button', { name: 'Hủy' })[0])
    await user.click(document.querySelector('.ant-popconfirm .ant-btn-primary'))
    await waitFor(() => expect(resApi.cancelReservation).toHaveBeenCalledWith(1))
    expect(await screen.findByText('Đã hủy')).toBeInTheDocument()
    expect(screen.getAllByRole('button', { name: 'Hủy' })).toHaveLength(1)
  })

  it('rỗng và lỗi API', async () => {
    resApi.fetchMyReservations.mockResolvedValueOnce([])
    const user = userEvent.setup()
    const { unmount } = render(<ProfilePage />)
    await user.click(screen.getByRole('tab', { name: 'Đặt trước' }))
    expect(await screen.findByText('Bạn chưa đặt trước cuốn sách nào')).toBeInTheDocument()
    unmount()
    resApi.fetchMyReservations.mockRejectedValue({ response: { data: { message: 'Lỗi tải đặt trước' } } })
    render(<ProfilePage />)
    await user.click(screen.getByRole('tab', { name: 'Đặt trước' }))
    expect(await screen.findByText('Lỗi tải đặt trước')).toBeInTheDocument()
  })
})
