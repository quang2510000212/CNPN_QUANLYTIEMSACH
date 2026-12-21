import { useState } from 'react'
import { Button, Drawer, Layout, Menu, Typography } from 'antd'
import {
  BarChartOutlined,
  BookOutlined,
  HomeOutlined,
  MenuOutlined,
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
import { useIsMobile } from '../hooks/useResponsive.js'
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
  const [drawerOpen, setDrawerOpen] = useState(false)
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const permissions = usePermissions()
  const { user } = useAuth()
  // Dưới 992px (breakpoint lg): Sider thu về 0 và nhường chỗ cho Drawer menu mở bằng nút ở header.
  const isMobile = useIsMobile()
  const visibleItems = filterMenuByPermission(menuItems, (code) => permissions.includes(code), user)

  const menu = (
    <Menu
      theme={isMobile ? 'light' : 'dark'}
      mode="inline"
      selectedKeys={[pathname]}
      defaultOpenKeys={['/muon-tra', '/quan-tri']}
      items={toAntdItems(visibleItems)}
      onClick={({ key }) => {
        setDrawerOpen(false)
        navigate(key)
      }}
      style={isMobile ? { borderInlineEnd: 0 } : undefined}
    />
  )

  return (
    <Layout style={{ minHeight: '100vh' }}>
      {!isMobile && (
        <Sider collapsible collapsed={collapsed} onCollapse={setCollapsed} breakpoint="lg" collapsedWidth={80}>
          <div style={{ height: 48, margin: 16, color: '#fff', fontWeight: 600, textAlign: 'center' }}>
            {collapsed ? 'TV' : APP_NAME}
          </div>
          {menu}
        </Sider>
      )}
      {isMobile && (
        <Drawer
          placement="left"
          size={260}
          open={drawerOpen}
          onClose={() => setDrawerOpen(false)}
          title={APP_NAME}
          styles={{ body: { padding: 0 } }}
        >
          {menu}
        </Drawer>
      )}
      <Layout style={{ minWidth: 0 }}>
        <Header
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 8,
            background: '#fff',
            padding: isMobile ? '0 12px' : '0 24px',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: 8, minWidth: 0 }}>
            {isMobile && (
              <Button
                type="text"
                icon={<MenuOutlined />}
                aria-label="Mở menu"
                onClick={() => setDrawerOpen(true)}
              />
            )}
            <Typography.Title level={isMobile ? 5 : 4} ellipsis style={{ margin: 0 }}>
              {APP_NAME}
            </Typography.Title>
          </div>
          <HeaderAuth />
        </Header>
        <Content
          style={{
            margin: isMobile ? 12 : 24,
            padding: isMobile ? 12 : 24,
            background: '#fff',
            minWidth: 0,
            overflowX: 'auto',
          }}
        >
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  )
}
