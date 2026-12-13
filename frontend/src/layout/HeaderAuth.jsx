import { Button, Space, Tag } from 'antd'
import { LoginOutlined, LogoutOutlined, UserAddOutlined } from '@ant-design/icons'
import { useAuth } from '../auth/useAuth.js'
import { useIsMobile } from '../hooks/useResponsive.js'
import NotificationBell from './NotificationBell.jsx'

export default function HeaderAuth() {
  const { authenticated, error, login, logout, register } = useAuth()
  // Màn hình nhỏ: nút chỉ hiện biểu tượng (aria-label giữ nguyên tên) để header gọn.
  const compact = useIsMobile()
  const label = (text) => (compact ? null : text)
  return (
    <Space size={compact ? 4 : 8}>
      {error && <Tag color="error">{compact ? 'Lỗi Keycloak' : 'Không kết nối được Keycloak'}</Tag>}
      {authenticated ? (
        <>
          <NotificationBell />
          <Button icon={<LogoutOutlined />} onClick={logout} aria-label="Đăng xuất">
            {label('Đăng xuất')}
          </Button>
        </>
      ) : (
        <>
          <Button icon={<UserAddOutlined />} onClick={register} aria-label="Đăng ký">
            {label('Đăng ký')}
          </Button>
          <Button type="primary" icon={<LoginOutlined />} onClick={login} aria-label="Đăng nhập">
            {label('Đăng nhập')}
          </Button>
        </>
      )}
    </Space>
  )
}
