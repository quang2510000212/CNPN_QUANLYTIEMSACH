import { createContext } from 'react'

// Giá trị mặc định = Khách (chưa đăng nhập); dùng khi không có AuthProvider (ví dụ test).
export const defaultAuthValue = {
  ready: false,
  authenticated: false,
  error: null,
  login: () => {},
  logout: () => {},
}

export const AuthContext = createContext(defaultAuthValue)
