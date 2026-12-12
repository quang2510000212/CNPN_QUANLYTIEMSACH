import axios from 'axios'
import keycloak, { refreshToken } from '../auth/keycloak.js'

export const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8081'

const client = axios.create({
  baseURL: API_URL,
  headers: { Accept: 'application/json' },
})

// Gắn Bearer token; refresh trước nếu token còn dưới 30 giây.
export async function attachToken(config) {
  if (keycloak.authenticated) {
    try {
      const token = await refreshToken()
      config.headers.Authorization = `Bearer ${token}`
    } catch {
      // Refresh thất bại (phiên hết hạn) -> đăng nhập lại.
      keycloak.login()
      throw new axios.CanceledError('Phiên đăng nhập đã hết hạn')
    }
  }
  return config
}

// Router đăng ký hàm điều hướng để 403 từ API chuyển sang trang /403.
let forbiddenHandler = null
export function setForbiddenHandler(fn) {
  forbiddenHandler = fn
}

// 401 -> chuyển sang trang đăng nhập Keycloak.
export function handleResponseError(error) {
  if (error.response?.status === 401) {
    keycloak.login({ redirectUri: window.location.href })
  } else if (error.response?.status === 403) {
    if (forbiddenHandler) forbiddenHandler()
    else window.location.assign('/403')
  }
  return Promise.reject(error)
}

client.interceptors.request.use(attachToken)
client.interceptors.response.use((response) => response, handleResponseError)

export default client
