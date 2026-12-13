import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('../auth/keycloak.js', () => ({
  default: { authenticated: false, token: 'abc', login: vi.fn() },
  refreshToken: vi.fn(),
}))

import keycloak, { refreshToken } from '../auth/keycloak.js'
import client, { API_URL, attachToken, handleResponseError, setForbiddenHandler } from './client.js'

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

  it('403 gọi handler đã đăng ký (điều hướng /403)', async () => {
    const handler = vi.fn()
    setForbiddenHandler(handler)
    await expect(handleResponseError({ response: { status: 403 } })).rejects.toBeTruthy()
    expect(handler).toHaveBeenCalledTimes(1)
    expect(keycloak.login).not.toHaveBeenCalled()
    setForbiddenHandler(null)
  })

  it('403 không có handler thì chuyển trang /403 bằng location.assign', async () => {
    const assign = vi.fn()
    vi.stubGlobal('location', { ...window.location, assign })
    setForbiddenHandler(null)
    await expect(handleResponseError({ response: { status: 403 } })).rejects.toBeTruthy()
    expect(assign).toHaveBeenCalledWith('/403')
    vi.unstubAllGlobals()
  })

  it('lỗi mạng (không có response) được ném lại nguyên vẹn', async () => {
    const error = new Error('Network Error')
    await expect(handleResponseError(error)).rejects.toBe(error)
    expect(keycloak.login).not.toHaveBeenCalled()
  })

  it('refresh lỗi trả về CanceledError với thông báo tiếng Việt', async () => {
    keycloak.authenticated = true
    refreshToken.mockRejectedValue(new Error('expired'))
    await expect(attachToken({ headers: {} })).rejects.toMatchObject({ message: 'Phiên đăng nhập đã hết hạn' })
  })

  it('cấu hình mặc định: baseURL và interceptor đã được gắn vào axios instance', async () => {
    expect(client.defaults.baseURL).toBe(API_URL)
    keycloak.authenticated = true
    refreshToken.mockResolvedValue('tok')
    const seen = []
    const response = await client.get('/api/ping', {
      adapter: async (config) => {
        seen.push(config.headers.Authorization)
        return { data: 'pong', status: 200, statusText: 'OK', headers: {}, config }
      },
    })
    expect(response.data).toBe('pong')
    expect(seen).toEqual(['Bearer tok'])
  })

  it('401 từ API qua interceptor response gọi login với redirectUri hiện tại', async () => {
    await expect(
      client.get('/api/x', {
        adapter: async (config) =>
          Promise.reject({ config, response: { status: 401, data: {}, headers: {}, config } }),
      }),
    ).rejects.toBeTruthy()
    expect(keycloak.login).toHaveBeenCalledWith({ redirectUri: window.location.href })
  })
})
