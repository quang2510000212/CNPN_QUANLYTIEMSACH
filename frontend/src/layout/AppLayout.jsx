import { useState } from 'react'
import { Layout, Menu, Typography } from 'antd'
import {
  BarChartOutlined,
  BookOutlined,
  HomeOutlined,
  SearchOutlined,
  SettingOutlined,
  SwapOutlined,
  TagsOutlined,
  TeamOutlined,
  UserOutlined,
} from '@ant-design/icons'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/useAuth.js'
import { usePermissions } from '../auth/usePermission.js'
import { MENU_ITEMS, filterMenuByPermission } from './menuItems.js'
import HeaderAuth from './HeaderAuth.jsx'

const { Header, Sider, Content } = Layout

export const APP_NAME = 'Thư viện RBAC'

const ICONS = {
  home: <HomeOutlined />,
  book: <BookOutlined />,
  team: <TeamOutlined />,
  swap: <SwapOutlined />,
  tags: <TagsOutlined />,
  search: <SearchOutlined />,
  setting: <SettingOutlined />,
  user: <UserOutlined />,
  chart: <BarChartOutlined />,
}

function toAntdItems(items) {
  return items.map(({ key, label, icon, children }) => ({
    key,
    label,
    icon: icon ? ICONS[icon] : undefined,
    children: children ? toAntdItems(children) : undefined,
  }))
}

export default function AppLayout({ menuItems = MENU_ITEMS }) {
  const [collapsed, setCollapsed] = useState(false)
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const permissions = usePermissions()
  const { user } = useAuth()
  const visibleItems = filterMenuByPermission(menuItems, (code) => permissions.includes(code), user)

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider collapsible collapsed={collapsed} onCollapse={setCollapsed} breakpoint="lg">
        <div style={{ height: 48, margin: 16, color: '#fff', fontWeight: 600, textAlign: 'center' }}>
          {collapsed ? 'TV' : APP_NAME}
        </div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[pathname]}
          defaultOpenKeys={['/muon-tra', '/quan-tri']}
          items={toAntdItems(visibleItems)}
          onClick={({ key }) => navigate(key)}
        />
      </Sider>
      <Layout>
        <Header
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            background: '#fff',
            padding: '0 24px',
          }}
        >
          <Typography.Title level={4} style={{ margin: 0 }}>
            {APP_NAME}
          </Typography.Title>
          <HeaderAuth />
        </Header>
        <Content style={{ margin: 24, padding: 24, background: '#fff' }}>
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  )
}
