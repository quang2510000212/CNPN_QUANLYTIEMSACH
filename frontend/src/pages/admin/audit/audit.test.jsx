import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import * as api from '../../../api/auditLogs.js'
import { AuthContext, defaultAuthValue } from '../../../auth/AuthContext.js'
import AppRoutes from '../../../routes/AppRoutes.jsx'
import AuditLogsPage from './AuditLogsPage.jsx'

vi.mock('../../../api/notifications.js')
vi.mock('../../../api/auditLogs.js')

const logs = [
  {
    id: 1, username: 'admin', action: 'PERMISSION_CHANGE', entityType: 'Role', entityId: 'READER',
    detail: 'Thêm BOOK_VIEW', ipAddress: '10.0.0.1', createdAt: '2026-12-10T03:00:00Z',
  },
]
const page = (content) => ({ content, page: 0, size: 20, totalElements: content.length, totalPages: 1 })

beforeEach(() => {
  vi.resetAllMocks()
  api.fetchAuditLogs.mockResolvedValue(page(logs))
})

describe('AuditLogsPage', () => {
  it('hiển thị bản ghi nhật ký', async () => {
    render(<AuditLogsPage />)
    expect(await screen.findByText('Thêm BOOK_VIEW')).toBeInTheDocument()
    expect(screen.getByText('PERMISSION_CHANGE')).toBeInTheDocument()
    expect(api.fetchAuditLogs).toHaveBeenCalledWith(
      expect.objectContaining({ page: 0, size: 20, username: undefined, action: undefined }),
    )
  })

  it('lọc theo username', async () => {
    const user = userEvent.setup()
    render(<AuditLogsPage />)
    await screen.findByText('Thêm BOOK_VIEW')
    await user.type(screen.getByPlaceholderText('Lọc theo tên đăng nhập'), 'admin{enter}')
    await waitFor(() =>
      expect(api.fetchAuditLogs).toHaveBeenLastCalledWith(expect.objectContaining({ username: 'admin' })),
    )
  })

  it('lọc theo action', async () => {
    render(<AuditLogsPage />)
    await screen.findByText('Thêm BOOK_VIEW')
    fireEvent.mouseDown(screen.getByRole('combobox', { name: 'Lọc theo hành động' }))
    fireEvent.click(await screen.findByTitle('BORROW'))
    await waitFor(() =>
      expect(api.fetchAuditLogs).toHaveBeenLastCalledWith(expect.objectContaining({ action: 'BORROW' })),
    )
  })

  it('lọc theo khoảng thời gian gửi from/to ISO', async () => {
    const user = userEvent.setup()
    render(<AuditLogsPage />)
    await screen.findByText('Thêm BOOK_VIEW')
    const [from, to] = screen.getAllByPlaceholderText(/ngày/)
    await user.click(from)
    await user.type(from, '01/12/2026')
    await user.keyboard('{Enter}')
    await user.type(to, '05/12/2026')
    await user.keyboard('{Enter}')
    await waitFor(() => {
      const last = api.fetchAuditLogs.mock.calls.at(-1)[0]
      expect(last.from).toMatch(/^\d{4}-\d{2}-\d{2}T/)
      expect(last.to).toMatch(/^\d{4}-\d{2}-\d{2}T/)
      expect(new Date(last.to) > new Date(last.from)).toBe(true)
    })
  })

  it('hiển thị lỗi khi tải thất bại', async () => {
    api.fetchAuditLogs.mockRejectedValue({ response: { data: { message: 'Lỗi máy chủ' } } })
    render(<AuditLogsPage />)
    expect(await screen.findByText('Lỗi máy chủ')).toBeInTheDocument()
  })
})

describe('Menu và route Nhật ký', () => {
  const renderAt = (permissions, path = '/quan-tri/nhat-ky') =>
    render(
      <AuthContext.Provider
        value={{ ...defaultAuthValue, ready: true, authenticated: true, user: { id: '1', permissions } }}
      >
        <MemoryRouter initialEntries={[path]}>
          <AppRoutes />
        </MemoryRouter>
      </AuthContext.Provider>,
    )

  it('có AUDIT_VIEW: thấy mục menu và trang', async () => {
    renderAt(['AUDIT_VIEW'])
    expect(screen.getByRole('menuitem', { name: /Nhật ký/ })).toBeInTheDocument()
    expect(await screen.findByRole('heading', { name: 'Nhật ký hoạt động' })).toBeInTheDocument()
  })

  it('thiếu AUDIT_VIEW: bị chuyển sang 403', async () => {
    renderAt(['USER_MANAGE'])
    expect(await screen.findByText('Bạn không có quyền truy cập trang này.')).toBeInTheDocument()
    expect(screen.queryByRole('menuitem', { name: /Nhật ký/ })).not.toBeInTheDocument()
  })
})
