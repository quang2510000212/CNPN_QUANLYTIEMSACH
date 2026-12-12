import { fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { AuthContext, defaultAuthValue } from '../../../auth/AuthContext.js'
import * as rolesApi from '../../../api/roles.js'
import * as api from '../../../api/users.js'
import UsersPage from './UsersPage.jsx'

vi.mock('../../../api/users.js')
vi.mock('../../../api/roles.js')

const users = [
  {
    id: 'me-id', username: 'admin', email: 'admin@x.vn', firstName: 'An', lastName: 'Nguyễn',
    enabled: true, roles: ['ADMIN'], createdAt: '2026-01-02T00:00:00Z',
  },
  {
    id: 'u2', username: 'thuthu', email: 'tt@x.vn', firstName: 'Bình', lastName: 'Trần',
    enabled: true, roles: ['LIBRARIAN'], createdAt: '2026-02-03T00:00:00Z',
  },
]
const page = (content, totalElements = content.length) => ({
  content, page: 0, size: 10, totalElements, totalPages: 1,
})

const auth = {
  ...defaultAuthValue,
  ready: true,
  authenticated: true,
  user: { id: 'me-id', username: 'admin', permissions: ['USER_MANAGE'] },
}
const renderPage = () =>
  render(
    <AuthContext.Provider value={auth}>
      <UsersPage />
    </AuthContext.Provider>,
  )

beforeEach(() => {
  vi.resetAllMocks()
  rolesApi.fetchRoles.mockResolvedValue([
    { name: 'ADMIN', description: '', system: true },
    { name: 'LIBRARIAN', description: '', system: true },
    { name: 'READER', description: '', system: true },
  ])
  api.fetchUsers.mockResolvedValue(page(users))
})

describe('UsersPage', () => {
  it('hiển thị danh sách và gọi API phân trang server', async () => {
    renderPage()
    expect(await screen.findByText('thuthu')).toBeInTheDocument()
    expect(api.fetchUsers).toHaveBeenCalledWith({
      search: undefined, role: undefined, enabled: undefined, page: 0, size: 10,
    })
  })

  it('tìm kiếm gọi lại API với search và về trang 0', async () => {
    const user = userEvent.setup()
    renderPage()
    await screen.findByText('thuthu')
    await user.type(screen.getByPlaceholderText(/Tìm theo/), 'thu{enter}')
    await waitFor(() =>
      expect(api.fetchUsers).toHaveBeenLastCalledWith(expect.objectContaining({ search: 'thu', page: 0 })),
    )
  })

  it('chặn tự khóa chính mình, khóa người khác gọi PUT enabled', async () => {
    const user = userEvent.setup()
    api.setUserEnabled.mockResolvedValue({})
    renderPage()
    await screen.findByText('thuthu')
    expect(screen.getByRole('switch', { name: 'Bật/tắt admin' })).toBeDisabled()
    await user.click(screen.getByRole('switch', { name: 'Bật/tắt thuthu' }))
    await waitFor(() => expect(api.setUserEnabled).toHaveBeenCalledWith('u2', false))
  })

  it('tạo người dùng: validate rồi gọi API', async () => {
    const user = userEvent.setup()
    api.createUser.mockResolvedValue({})
    renderPage()
    await screen.findByText('thuthu')
    await user.click(screen.getByRole('button', { name: /Tạo người dùng/ }))
    const dialog = await screen.findByRole('dialog')
    await user.click(within(dialog).getByRole('button', { name: 'Lưu' }))
    expect(await within(dialog).findByText('Vui lòng nhập tên đăng nhập')).toBeInTheDocument()
    expect(api.createUser).not.toHaveBeenCalled()

    await user.type(within(dialog).getByLabelText('Tên đăng nhập'), 'docgia1')
    await user.type(within(dialog).getByLabelText('Email'), 'dg1@x.vn')
    await user.type(within(dialog).getByLabelText('Họ'), 'Lê')
    await user.type(within(dialog).getByLabelText('Tên'), 'Cường')
    await user.type(within(dialog).getByLabelText('Mật khẩu tạm'), 'Matkhau123')
    await user.click(within(dialog).getByRole('button', { name: 'Lưu' }))
    await waitFor(() =>
      expect(api.createUser).toHaveBeenCalledWith({
        username: 'docgia1', email: 'dg1@x.vn', lastName: 'Lê', firstName: 'Cường',
        password: 'Matkhau123', roles: ['READER'],
      }),
    )
  })

  it('sửa thông tin gọi PUT users/{id}', async () => {
    const user = userEvent.setup()
    api.updateUser.mockResolvedValue({})
    renderPage()
    await screen.findByText('thuthu')
    await user.click(screen.getAllByRole('button', { name: /Sửa/ })[1])
    const dialog = await screen.findByRole('dialog')
    const email = within(dialog).getByLabelText('Email')
    await user.clear(email)
    await user.type(email, 'moi@x.vn')
    await user.click(within(dialog).getByRole('button', { name: 'Lưu' }))
    await waitFor(() =>
      expect(api.updateUser).toHaveBeenCalledWith('u2', {
        email: 'moi@x.vn', firstName: 'Bình', lastName: 'Trần',
      }),
    )
  })

  it('đổi vai trò gọi PUT roles', async () => {
    const user = userEvent.setup()
    api.setUserRoles.mockResolvedValue({})
    renderPage()
    await screen.findByText('thuthu')
    await user.click(screen.getAllByRole('button', { name: /Đổi vai trò/ })[1])
    const dialog = await screen.findByRole('dialog')
    fireEvent.mouseDown(within(dialog).getByRole('combobox'))
    fireEvent.click(await screen.findByTitle('READER'))
    await user.click(within(dialog).getByRole('button', { name: 'Lưu' }))
    await waitFor(() => expect(api.setUserRoles).toHaveBeenCalledWith('u2', ['LIBRARIAN', 'READER']))
  })

  it('gửi email đặt lại mật khẩu sau khi xác nhận', async () => {
    const user = userEvent.setup()
    api.resetUserPassword.mockResolvedValue()
    renderPage()
    await screen.findByText('thuthu')
    await user.click(screen.getAllByRole('button', { name: /Đặt lại mật khẩu/ })[1])
    await user.click(await screen.findByRole('button', { name: 'Gửi' }))
    await waitFor(() => expect(api.resetUserPassword).toHaveBeenCalledWith('u2'))
  })

  it('hiển thị lỗi khi tải thất bại', async () => {
    api.fetchUsers.mockRejectedValue({ response: { data: { message: 'Keycloak không phản hồi' } } })
    renderPage()
    expect(await screen.findByText('Keycloak không phản hồi')).toBeInTheDocument()
  })
})
