import { useAnyPermission } from './usePermission.js'

/**
 * Chỉ hiển thị children nếu người dùng có quyền.
 * <Can perm="BOOK_MANAGE"><Button/></Can>  hoặc  <Can anyOf={['A','B']}>...</Can>
 */
export default function Can({ perm, anyOf, fallback = null, children }) {
  const codes = anyOf ?? (perm ? [perm] : [])
  const allowed = useAnyPermission(codes)
  return allowed ? children : fallback
}
