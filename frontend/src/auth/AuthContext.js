import { createContext } from 'react'

// Giá trị mặc định = Khách (chưa đăng nhập); dùng khi không có AuthProvider (ví dụ test).
export const defaultAuthValue = {
  ready: false,
  authenticated: false,
  user: null, // { id, username, email, fullName, roles, permissions } từ GET /api/me
  error: null,
  login: () => {},
  logout: () => {},
  register: () => {},
}

export const AuthContext = createContext(defaultAuthValue)
