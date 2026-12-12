import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as api from '../../api/me.js'
import { AuthContext, defaultAuthValue } from '../../auth/AuthContext.js'
import AppRoutes from '../../routes/AppRoutes.jsx'
import ProfilePage from './ProfilePage.jsx'

vi.mock('../../api/me.js')

const profile = {
  id: 7, cardNumber: 'DG000123', fullName: 'Nguyễn Văn A', email: 'a@x.vn', phone: '',
  type: 'STUDENT', cardExpiry: '2027-12-14', status: 'ACTIVE',
}

beforeEach(() => {
  vi.resetAllMocks()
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
