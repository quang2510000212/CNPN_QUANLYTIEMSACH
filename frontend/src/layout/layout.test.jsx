import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { describe, expect, it, vi } from 'vitest'
import { AuthContext, defaultAuthValue } from '../auth/AuthContext.js'
import { setViewportWidth } from '../test/viewport.js'
import AppLayout from './AppLayout.jsx'

vi.mock('../api/notifications.js')

const auth = {
  ...defaultAuthValue,
  ready: true,
  authenticated: false,
  user: { id: '1', username: 'u', permissions: ['BOOK_VIEW'] },
}

const renderLayout = (value = auth) =>
  render(
    <AuthContext.Provider value={value}>
      <MemoryRouter initialEntries={['/']}>
        <Routes>
          <Route element={<AppLayout />}>
            <Route index element={<div>Trang chủ nội dung</div>} />
            <Route path="tra-cuu" element={<div>Trang tra cứu nội dung</div>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )

const resize = (width) => act(() => setViewportWidth(width))

describe('AppLayout responsive (KAN-154)', () => {
  it('desktop (>= 992px): Sider hiện menu, không có nút mở menu', () => {
    renderLayout()
    expect(screen.getByRole('menuitem', { name: /Tra cứu sách/ })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Mở menu' })).not.toBeInTheDocument()
    expect(document.querySelector('.ant-layout-sider')).toBeInTheDocument()
  })

  it('dưới 992px: Sider biến mất, có nút mở menu và menu nằm trong Drawer', async () => {
    setViewportWidth(800)
    renderLayout()
    expect(document.querySelector('.ant-layout-sider')).not.toBeInTheDocument()
    expect(screen.queryByRole('menuitem', { name: /Tra cứu sách/ })).not.toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Mở menu' }))
    const dialog = await screen.findByRole('dialog')
    expect(within(dialog).getByRole('menuitem', { name: /Tra cứu sách/ })).toBeInTheDocument()
  })

  it('chọn mục trong Drawer thì điều hướng và đóng Drawer', async () => {
    setViewportWidth(600)
    renderLayout()
    await userEvent.click(screen.getByRole('button', { name: 'Mở menu' }))
    const dialog = await screen.findByRole('dialog')
    await userEvent.click(within(dialog).getByRole('menuitem', { name: /Tra cứu sách/ }))
    expect(await screen.findByText('Trang tra cứu nội dung')).toBeInTheDocument()
    await waitFor(() => expect(document.querySelector('.ant-drawer-open')).not.toBeInTheDocument())
  })

  it('đổi kích thước cửa sổ: thu nhỏ rồi phóng to lại thì về Sider', async () => {
    renderLayout()
    resize(500)
    expect(await screen.findByRole('button', { name: 'Mở menu' })).toBeInTheDocument()
    resize(1400)
    await waitFor(() => expect(screen.queryByRole('button', { name: 'Mở menu' })).not.toBeInTheDocument())
    expect(document.querySelector('.ant-layout-sider')).toBeInTheDocument()
  })

  it('header gọn trên mobile: nút chỉ còn biểu tượng nhưng vẫn có tên truy cập', () => {
    setViewportWidth(500)
    renderLayout()
    const login = screen.getByRole('button', { name: 'Đăng nhập' })
    expect(login).toBeInTheDocument()
    expect(login).not.toHaveTextContent('Đăng nhập')
  })

  it('header đầy đủ chữ trên desktop', () => {
    renderLayout()
    expect(screen.getByRole('button', { name: 'Đăng nhập' })).toHaveTextContent('Đăng nhập')
  })
})
