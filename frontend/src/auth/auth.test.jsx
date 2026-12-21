import { render, renderHook, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import AppRoutes from '../routes/AppRoutes.jsx'
import { AuthContext, defaultAuthValue } from './AuthContext.js'
import Can from './Can.jsx'
import RequirePermission from './RequirePermission.jsx'
import { useAnyPermission, usePermission } from './usePermission.js'

vi.mock('../api/notifications.js')

const makeAuth = (permissions, overrides = {}) => ({
  ...defaultAuthValue,
  ready: true,
  authenticated: true,
  user: { id: '1', username: 'u', email: 'u@x', fullName: 'U', roles: [], permissions },
  ...overrides,
})

const withAuth = (value) => ({ children }) => (
  <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
)

describe('usePermission / useAnyPermission', () => {
  it('đúng theo danh sách quyền', () => {
    const wrapper = withAuth(makeAuth(['BOOK_VIEW']))
    expect(renderHook(() => usePermission('BOOK_VIEW'), { wrapper }).result.current).toBe(true)
    expect(renderHook(() => usePermission('BOOK_MANAGE'), { wrapper }).result.current).toBe(false)
    expect(renderHook(() => useAnyPermission(['X', 'BOOK_VIEW']), { wrapper }).result.current).toBe(true)
    expect(renderHook(() => useAnyPermission(['X', 'Y']), { wrapper }).result.current).toBe(false)
  })

  it('Khách không có quyền nào', () => {
    expect(renderHook(() => usePermission('BOOK_VIEW')).result.current).toBe(false)
  })
})

describe('Can', () => {
  it('hiện khi có quyền, ẩn khi thiếu', () => {
    const { rerender } = render(
      <Can perm="BOOK_MANAGE">
        <button>Thêm sách</button>
      </Can>,
      { wrapper: withAuth(makeAuth(['BOOK_MANAGE'])) },
    )
    expect(screen.getByText('Thêm sách')).toBeInTheDocument()
    rerender(
      <AuthContext.Provider value={makeAuth(['BOOK_VIEW'])}>
        <Can perm="BOOK_MANAGE">
          <button>Thêm sách</button>
        </Can>
      </AuthContext.Provider>,
    )
    expect(screen.queryByText('Thêm sách')).not.toBeInTheDocument()
  })
})

function renderGuard(auth) {
  return render(
    <AuthContext.Provider value={auth}>
      <MemoryRouter initialEntries={['/bi-mat']}>
        <Routes>
          <Route
            path="/bi-mat"
            element={
              <RequirePermission perm="ROLE_MANAGE">
                <div>Nội dung bí mật</div>
              </RequirePermission>
            }
          />
          <Route path="/403" element={<div>Trang 403</div>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

describe('RequirePermission', () => {
  it('có quyền -> hiện nội dung', () => {
    renderGuard(makeAuth(['ROLE_MANAGE']))
    expect(screen.getByText('Nội dung bí mật')).toBeInTheDocument()
  })

  it('thiếu quyền -> /403', () => {
    renderGuard(makeAuth(['BOOK_VIEW']))
    expect(screen.getByText('Trang 403')).toBeInTheDocument()
  })

  it('chưa đăng nhập -> gọi login', () => {
    const login = vi.fn()
    renderGuard({ ...defaultAuthValue, ready: true, authenticated: false, login })
    expect(login).toHaveBeenCalled()
    expect(screen.queryByText('Nội dung bí mật')).not.toBeInTheDocument()
  })
})

describe('Menu theo quyền', () => {
  const renderApp = (auth) =>
    render(
      <AuthContext.Provider value={auth}>
        <MemoryRouter initialEntries={['/']}>
          <AppRoutes />
        </MemoryRouter>
      </AuthContext.Provider>,
    )

  it('Khách chỉ thấy Trang chủ', () => {
    renderApp({ ...defaultAuthValue, ready: true })
    expect(screen.getByRole('menuitem', { name: /Trang chủ/ })).toBeInTheDocument()
    expect(screen.queryByRole('menuitem', { name: /Quản lý sách/ })).not.toBeInTheDocument()
    expect(screen.queryByText('Quản trị')).not.toBeInTheDocument()
  })

  it('Thủ thư thấy sách/độc giả/mượn trả, không thấy quản trị', () => {
    renderApp(makeAuth(['BOOK_VIEW', 'READER_VIEW', 'LOAN_CREATE']))
    expect(screen.getByRole('menuitem', { name: /Quản lý sách/ })).toBeInTheDocument()
    expect(screen.getByRole('menuitem', { name: /Mượn trả/ })).toBeInTheDocument()
    expect(screen.getByRole('menuitem', { name: /Lập phiếu/ })).toBeInTheDocument()
    expect(screen.getByRole('menuitem', { name: /Phiếu & đặt trước/ })).toBeInTheDocument()
    expect(screen.queryByRole('menuitem', { name: /Trả sách/ })).not.toBeInTheDocument()
    expect(screen.queryByRole('menuitem', { name: /Khoản phạt/ })).not.toBeInTheDocument()
    expect(screen.queryByText('Quản trị')).not.toBeInTheDocument()
  })

  it('nhóm Mượn trả hiện Trả sách và Khoản phạt theo quyền', () => {
    renderApp(makeAuth(['LOAN_RETURN', 'FINE_MANAGE']))
    expect(screen.getByRole('menuitem', { name: /Trả sách/ })).toBeInTheDocument()
    expect(screen.getByRole('menuitem', { name: /Khoản phạt/ })).toBeInTheDocument()
    expect(screen.queryByRole('menuitem', { name: /Lập phiếu/ })).not.toBeInTheDocument()
  })

  it('Admin thấy mục quản trị', () => {
    renderApp(makeAuth(['ROLE_MANAGE', 'USER_MANAGE']))
    expect(screen.getByText('Quản trị')).toBeInTheDocument()
    expect(screen.getByRole('menuitem', { name: /Vai trò & quyền/ })).toBeInTheDocument()
  })
})
