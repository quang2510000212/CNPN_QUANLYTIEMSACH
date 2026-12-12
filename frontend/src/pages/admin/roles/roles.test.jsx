import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import RolesPage from './RolesPage.jsx'
import * as api from '../../../api/roles.js'

vi.mock('../../../api/roles.js')

const roles = [
  { name: 'ADMIN', description: 'Quản trị viên', system: true },
  { name: 'READER', description: 'Độc giả', system: true },
  { name: 'ACCOUNTANT', description: 'Kế toán', system: false },
]
const permissions = [
  { id: 1, code: 'BOOK_VIEW', module: 'Sách', description: 'Xem sách' },
  { id: 2, code: 'BOOK_MANAGE', module: 'Sách', description: 'Quản lý sách' },
  { id: 3, code: 'ROLE_MANAGE', module: 'Quản trị', description: 'Quản lý vai trò' },
]
const matrix = {
  ADMIN: ['BOOK_VIEW', 'BOOK_MANAGE', 'ROLE_MANAGE'],
  READER: ['BOOK_VIEW'],
  ACCOUNTANT: [],
}

beforeEach(() => {
  vi.resetAllMocks()
  api.fetchRoles.mockResolvedValue(roles)
  api.fetchRolePermissions.mockResolvedValue({ roles, permissions, matrix })
})

describe('Tab Vai trò', () => {
  it('hiển thị vai trò, tag Hệ thống và khóa xóa vai trò hệ thống', async () => {
    render(<RolesPage />)
    expect(await screen.findByText('ACCOUNTANT')).toBeInTheDocument()
    expect(screen.getAllByText('Hệ thống')).toHaveLength(2)
    const deleteButtons = screen.getAllByRole('button', { name: /Xóa/ })
    expect(deleteButtons[0]).toBeDisabled()
    expect(deleteButtons[1]).toBeDisabled()
    expect(deleteButtons[2]).toBeEnabled()
  })

  it('validate tên vai trò theo regex', async () => {
    const user = userEvent.setup()
    render(<RolesPage />)
    await screen.findByText('ACCOUNTANT')
    await user.click(screen.getByRole('button', { name: /Thêm vai trò/ }))
    await user.type(await screen.findByLabelText('Tên vai trò'), 'abc')
    await user.click(screen.getByRole('button', { name: 'Lưu' }))
    expect(await screen.findByText(/Tên phải khớp/)).toBeInTheDocument()
    expect(api.createRole).not.toHaveBeenCalled()
  })

  it('thêm vai trò gọi API', async () => {
    const user = userEvent.setup()
    api.createRole.mockResolvedValue({ name: 'AUDITOR', description: 'Kiểm toán', system: false })
    render(<RolesPage />)
    await screen.findByText('ACCOUNTANT')
    await user.click(screen.getByRole('button', { name: /Thêm vai trò/ }))
    await user.type(await screen.findByLabelText('Tên vai trò'), 'AUDITOR')
    await user.type(screen.getByLabelText('Mô tả'), 'Kiểm toán')
    await user.click(screen.getByRole('button', { name: 'Lưu' }))
    await waitFor(() =>
      expect(api.createRole).toHaveBeenCalledWith({ name: 'AUDITOR', description: 'Kiểm toán' }),
    )
  })

  it('xóa vai trò qua Popconfirm', async () => {
    const user = userEvent.setup()
    api.deleteRole.mockResolvedValue()
    render(<RolesPage />)
    await screen.findByText('ACCOUNTANT')
    await user.click(screen.getAllByRole('button', { name: /Xóa/ })[2])
    await user.click(await screen.findByRole('button', { name: 'Xóa', hidden: false, exact: true }))
    await waitFor(() => expect(api.deleteRole).toHaveBeenCalledWith('ACCOUNTANT'))
  })
})

describe('Tab Ma trận quyền', () => {
  const openMatrix = async (user) => {
    render(<RolesPage />)
    await user.click(screen.getByRole('tab', { name: 'Ma trận quyền' }))
    return screen.findByRole('checkbox', { name: 'READER - BOOK_VIEW' })
  }

  it('render ma trận từ dữ liệu', async () => {
    const user = userEvent.setup()
    await openMatrix(user)
    expect(screen.getByText('Module: Sách')).toBeInTheDocument()
    expect(screen.getByText('Module: Quản trị')).toBeInTheDocument()
    expect(screen.getByRole('checkbox', { name: 'READER - BOOK_VIEW' })).toBeChecked()
    expect(screen.getByRole('checkbox', { name: 'READER - BOOK_MANAGE' })).not.toBeChecked()
    expect(screen.getByRole('checkbox', { name: 'ADMIN - ROLE_MANAGE' })).toBeChecked()
  })

  it('tick ô, đánh dấu chưa lưu và Lưu gọi đúng API', async () => {
    const user = userEvent.setup()
    api.saveRolePermissions.mockResolvedValue({ role: 'READER', permissions: ['BOOK_VIEW', 'BOOK_MANAGE'] })
    await openMatrix(user)
    expect(screen.getByRole('button', { name: 'Lưu READER' })).toBeDisabled()
    await user.click(screen.getByRole('checkbox', { name: 'READER - BOOK_MANAGE' }))
    expect(screen.getAllByText('Chưa lưu').length).toBeGreaterThan(0)
    await user.click(screen.getByRole('button', { name: 'Lưu READER' }))
    await waitFor(() =>
      expect(api.saveRolePermissions).toHaveBeenCalledWith('READER', ['BOOK_VIEW', 'BOOK_MANAGE']),
    )
    await waitFor(() => expect(screen.queryAllByText('Chưa lưu')).toHaveLength(0))
  })

  it('cảnh báo và chặn lưu khi bỏ ROLE_MANAGE của ADMIN', async () => {
    const user = userEvent.setup()
    await openMatrix(user)
    await user.click(screen.getByRole('checkbox', { name: 'ADMIN - ROLE_MANAGE' }))
    expect(screen.getByText(/Không thể bỏ quyền ROLE_MANAGE khỏi vai trò ADMIN/)).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Lưu ADMIN' })).toBeDisabled()
    expect(screen.getAllByText('Chưa lưu').length).toBeGreaterThan(0)
  })
})
