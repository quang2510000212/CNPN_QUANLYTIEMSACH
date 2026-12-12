import Keycloak from 'keycloak-js'

const keycloak = new Keycloak({
  url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8080',
  realm: import.meta.env.VITE_KEYCLOAK_REALM || 'thu-vien',
  clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'thuvien-frontend',
})

// Số giây còn lại tối thiểu của access token; dưới ngưỡng này sẽ refresh.
export const MIN_TOKEN_VALIDITY = 30

let initPromise = null

/**
 * Khởi tạo Keycloak đúng một lần (an toàn với React StrictMode, vốn chạy effect 2 lần).
 * Trả về Promise<boolean> = đã đăng nhập hay chưa.
 */
export function initKeycloak() {
  if (!initPromise) {
    keycloak.onTokenExpired = () => {
      refreshToken().catch(() => keycloak.login())
    }
    initPromise = keycloak.init({
      onLoad: 'check-sso',
      pkceMethod: 'S256',
      silentCheckSsoRedirectUri: `${window.location.origin}/silent-check-sso.html`,
      checkLoginIframe: false,
    })
  }
  return initPromise
}

/** Refresh token nếu sắp hết hạn; trả về token hiện hành. */
export async function refreshToken() {
  await keycloak.updateToken(MIN_TOKEN_VALIDITY)
  return keycloak.token
}

export default keycloak
