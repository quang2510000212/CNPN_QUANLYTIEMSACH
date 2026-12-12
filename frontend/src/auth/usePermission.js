import { useAuth } from './useAuth.js'

/** Danh sách mã quyền của người dùng hiện tại ([] nếu là Khách). */
export function usePermissions() {
  const { user } = useAuth()
  return user?.permissions ?? []
}

/** true nếu người dùng có quyền `code`. */
export function usePermission(code) {
  return usePermissions().includes(code)
}

/** true nếu người dùng có ít nhất một quyền trong `codes`. */
export function useAnyPermission(codes) {
  const permissions = usePermissions()
  return codes.some((code) => permissions.includes(code))
}
