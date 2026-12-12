import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('../auth/keycloak.js', () => ({
  default: { authenticated: false, token: 'abc', login: vi.fn() },
  refreshToken: vi.fn(),
}))

import keycloak, { refreshToken } from '../auth/keycloak.js'
import { attachToken, handleResponseError } from './client.js'

describe('axios client', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    keycloak.authenticated = false
  })

  it('không gắn token khi là Khách', async () => {
    const config = await attachToken({ headers: {} })
    expect(config.headers.Authorization).toBeUndefined()
    expect(refreshToken).not.toHaveBeenCalled()
  })

  it('gắn Bearer token sau khi refresh khi đã đăng nhập', async () => {
    keycloak.authenticated = true
    refreshToken.mockResolvedValue('new-token')
    const config = await attachToken({ headers: {} })
    expect(config.headers.Authorization).toBe('Bearer new-token')
  })

  it('refresh lỗi thì chuyển sang đăng nhập', async () => {
    keycloak.authenticated = true
    refreshToken.mockRejectedValue(new Error('expired'))
    await expect(attachToken({ headers: {} })).rejects.toBeTruthy()
    expect(keycloak.login).toHaveBeenCalled()
  })

  it('401 gọi keycloak.login', async () => {
    await expect(handleResponseError({ response: { status: 401 } })).rejects.toBeTruthy()
    expect(keycloak.login).toHaveBeenCalled()
  })

  it('lỗi khác 401 không gọi login', async () => {
    await expect(handleResponseError({ response: { status: 500 } })).rejects.toBeTruthy()
    expect(keycloak.login).not.toHaveBeenCalled()
  })
})
