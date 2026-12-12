import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as booksApi from './api/books.js'
import AppRoutes from './routes/AppRoutes.jsx'

vi.mock('./api/books.js')

beforeEach(() => {
  booksApi.fetchBooks.mockResolvedValue({ content: [], totalElements: 0 })
})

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
    expect(screen.getByRole('menuitem', { name: /Trang chủ/ })).toBeInTheDocument()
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
