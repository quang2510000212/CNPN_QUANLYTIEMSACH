import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { describe, expect, it } from 'vitest'
import AppRoutes from './routes/AppRoutes.jsx'

const renderAt = (path) =>
  render(
    <MemoryRouter initialEntries={[path]}>
      <AppRoutes />
    </MemoryRouter>,
  )

describe('Layout', () => {
  it('hiển thị tên ứng dụng, menu và trang chủ', () => {
    renderAt('/')
    expect(screen.getAllByText('Thư viện RBAC').length).toBeGreaterThan(0)
    expect(screen.getByRole('menuitem', { name: /Quản lý sách/ })).toBeInTheDocument()
    expect(screen.getByRole('heading', { name: 'Trang chủ' })).toBeInTheDocument()
  })

  it('đường dẫn lạ hiển thị 404', () => {
    renderAt('/khong-co')
    expect(screen.getByText('Trang bạn tìm không tồn tại.')).toBeInTheDocument()
  })
})

describe('Header (Khách)', () => {
  it('có nút Đăng nhập khi chưa đăng nhập', () => {
    renderAt('/')
    expect(screen.getByRole('button', { name: /Đăng nhập/ })).toBeInTheDocument()
  })
})
