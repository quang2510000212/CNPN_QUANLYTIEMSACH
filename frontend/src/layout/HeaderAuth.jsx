import { Button, Space, Tag } from 'antd'
import { LoginOutlined, LogoutOutlined, UserAddOutlined } from '@ant-design/icons'
import { useAuth } from '../auth/useAuth.js'
import NotificationBell from './NotificationBell.jsx'

export default function HeaderAuth() {
  const { authenticated, error, login, logout, register } = useAuth()
  return (
    <Space>
      {error && <Tag color="error">Không kết nối được Keycloak</Tag>}
      {authenticated ? (
        <>
          <NotificationBell />
          <Button icon={<LogoutOutlined />} onClick={logout}>
            Đăng xuất
          </Button>
        </>
      ) : (
        <>
          <Button icon={<UserAddOutlined />} onClick={register}>
            Đăng ký
          </Button>
          <Button type="primary" icon={<LoginOutlined />} onClick={login}>
            Đăng nhập
          </Button>
        </>
      )}
    </Space>
  )
}
