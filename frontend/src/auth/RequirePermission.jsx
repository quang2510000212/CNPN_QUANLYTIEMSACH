import { useEffect } from 'react'
import { Spin } from 'antd'
import { Navigate } from 'react-router-dom'
import { useAuth } from './useAuth.js'
import { useAnyPermission } from './usePermission.js'

const Loading = () => (
  <div style={{ display: 'grid', placeItems: 'center', padding: 48 }}>
    <Spin size="large" />
  </div>
)

/**
 * Route guard: chưa đăng nhập -> trang đăng nhập Keycloak; thiếu quyền -> /403.
 * `perm` là một mã quyền hoặc mảng mã (chỉ cần một trong số đó).
 */
export default function RequirePermission({ perm, children }) {
  const { ready, authenticated, user, login } = useAuth()
  const codes = Array.isArray(perm) ? perm : [perm]
  const hasPerm = useAnyPermission(codes)
  const allowed = perm == null || hasPerm // không truyền perm = chỉ cần đăng nhập
  const needLogin = ready && !authenticated

  useEffect(() => {
    if (needLogin) login()
  }, [needLogin, login])

  if (!ready || needLogin || (authenticated && !user)) return <Loading />
  if (!allowed) return <Navigate to="/403" replace />
  return children
}
