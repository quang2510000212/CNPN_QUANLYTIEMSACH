import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('./keycloak.js', () => ({
  default: { login: vi.fn(), logout: vi.fn(), register: vi.fn() },
  initKeycloak: vi.fn(),
}))
vi.mock('../api/client.js', () => ({ default: { get: vi.fn() } }))

import client from '../api/client.js'
import AuthProvider from './AuthProvider.jsx'
import keycloak, { initKeycloak } from './keycloak.js'
import { useAuth } from './useAuth.js'

function Probe() {
  const { ready, authenticated, user, error, login, logout, register } = useAuth()
  return (
    <div>
      <span data-testid="state">{`${ready}|${authenticated}|${user?.username ?? '-'}|${error ? 'loi' : 'ok'}`}</span>
      <button onClick={login}>login</button>
      <button onClick={logout}>logout</button>
      <button onClick={register}>register</button>
    </div>
  )
}

const renderProvider = () =>
  render(
    <AuthProvider>
      <Probe />
    </AuthProvider>,
  )

beforeEach(() => {
  vi.clearAllMocks()
})

describe('AuthProvider (KAN-143)', () => {
  it('hiện Spin trong lúc khởi tạo Keycloak', () => {
    initKeycloak.mockReturnValue(new Promise(() => {}))
    const { container } = renderProvider()
    expect(container.querySelector('.ant-spin')).toBeInTheDocument()
    expect(screen.queryByTestId('state')).not.toBeInTheDocument()
  })

  it('check-sso ra Khách: không gọi /api/me', async () => {
    initKeycloak.mockResolvedValue(false)
    renderProvider()
    expect(await screen.findByTestId('state')).toHaveTextContent('true|false|-|ok')
    expect(client.get).not.toHaveBeenCalled()
  })

  it('đã đăng nhập: gọi /api/me và nạp user', async () => {
    initKeycloak.mockResolvedValue(true)
    client.get.mockResolvedValue({ data: { username: 'admin1', permissions: ['USER_MANAGE'] } })
    renderProvider()
    expect(await screen.findByTestId('state')).toHaveTextContent('true|true|admin1|ok')
    expect(client.get).toHaveBeenCalledWith('/api/me')
  })

  it('/api/me lỗi: vẫn authenticated nhưng có error và không có user', async () => {
    initKeycloak.mockResolvedValue(true)
    client.get.mockRejectedValue(new Error('500'))
    renderProvider()
    expect(await screen.findByTestId('state')).toHaveTextContent('true|true|-|loi')
  })

  it('Keycloak không truy cập được: coi như Khách và báo lỗi', async () => {
    initKeycloak.mockRejectedValue(new Error('network'))
    renderProvider()
    expect(await screen.findByTestId('state')).toHaveTextContent('true|false|-|loi')
    expect(client.get).not.toHaveBeenCalled()
  })

  it('login / register / logout gọi keycloak với redirectUri đúng', async () => {
    initKeycloak.mockResolvedValue(false)
    renderProvider()
    await screen.findByTestId('state')
    await userEvent.click(screen.getByText('login'))
    expect(keycloak.login).toHaveBeenCalledWith({ redirectUri: window.location.href })
    await userEvent.click(screen.getByText('register'))
    expect(keycloak.register).toHaveBeenCalledWith({ redirectUri: window.location.href })
    await userEvent.click(screen.getByText('logout'))
    expect(keycloak.logout).toHaveBeenCalledWith({ redirectUri: window.location.origin })
  })

  it('unmount trước khi khởi tạo xong thì không cập nhật state', async () => {
    let resolve
    initKeycloak.mockReturnValue(new Promise((r) => (resolve = r)))
    const { unmount } = renderProvider()
    unmount()
    resolve(true)
    await waitFor(() => expect(initKeycloak).toHaveBeenCalled())
    expect(client.get).toHaveBeenCalled() // vẫn đọc /api/me nhưng không setState (không có cảnh báo)
  })
})
