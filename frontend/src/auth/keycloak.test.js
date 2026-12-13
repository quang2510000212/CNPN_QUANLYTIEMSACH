import { beforeEach, describe, expect, it, vi } from 'vitest'

const instance = vi.hoisted(() => ({
  init: vi.fn(),
  updateToken: vi.fn(),
  login: vi.fn(),
  token: 'tok-1',
  onTokenExpired: null,
}))
const ctor = vi.hoisted(() => vi.fn())

vi.mock('keycloak-js', () => ({
  default: function Keycloak(config) {
    ctor(config)
    return instance
  },
}))

// Mỗi test nạp lại module để initPromise (singleton) về trạng thái ban đầu.
async function load() {
  vi.resetModules()
  return import('./keycloak.js')
}

beforeEach(() => {
  vi.clearAllMocks()
  instance.onTokenExpired = null
  instance.init.mockResolvedValue(true)
})

describe('keycloak (KAN-143)', () => {
  it('cấu hình mặc định khi không có biến môi trường VITE_*', async () => {
    await load()
    expect(ctor).toHaveBeenCalledWith({
      url: 'http://localhost:8080',
      realm: 'thu-vien',
      clientId: 'thuvien-frontend',
    })
  })

  it('initKeycloak dùng check-sso + PKCE và chỉ khởi tạo một lần', async () => {
    const { initKeycloak } = await load()
    const a = initKeycloak()
    const b = initKeycloak()
    expect(a).toBe(b)
    expect(await a).toBe(true)
    expect(instance.init).toHaveBeenCalledTimes(1)
    expect(instance.init).toHaveBeenCalledWith({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
      checkLoginIframe: false,
    })
  })

  it('refreshToken gọi updateToken(30) và trả token hiện hành', async () => {
    const { refreshToken, MIN_TOKEN_VALIDITY } = await load()
    instance.updateToken.mockResolvedValue(true)
    expect(MIN_TOKEN_VALIDITY).toBe(30)
    expect(await refreshToken()).toBe('tok-1')
    expect(instance.updateToken).toHaveBeenCalledWith(30)
  })

  it('refreshToken ném lỗi khi updateToken thất bại', async () => {
    const { refreshToken } = await load()
    instance.updateToken.mockRejectedValue(new Error('expired'))
    await expect(refreshToken()).rejects.toThrow('expired')
  })

  it('token hết hạn: refresh thành công thì không đăng nhập lại', async () => {
    const { initKeycloak } = await load()
    await initKeycloak()
    instance.updateToken.mockResolvedValue(true)
    instance.onTokenExpired()
    await vi.waitFor(() => expect(instance.updateToken).toHaveBeenCalled())
    expect(instance.login).not.toHaveBeenCalled()
  })

  it('token hết hạn: refresh thất bại thì gọi login', async () => {
    const { initKeycloak } = await load()
    await initKeycloak()
    instance.updateToken.mockRejectedValue(new Error('expired'))
    instance.onTokenExpired()
    await vi.waitFor(() => expect(instance.login).toHaveBeenCalled())
  })
})
