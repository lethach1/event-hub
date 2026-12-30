import {
  CalendarOutlined,
  CheckCircleOutlined,
  DashboardOutlined,
  ProfileOutlined,
  RollbackOutlined,
  TagsOutlined,
  TeamOutlined,
  UserOutlined,
  WalletOutlined,
} from '@ant-design/icons'
import { Layout, Menu } from 'antd'
import { Link, useLocation } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import type { UserRole } from '../types/enums'
import { OrganizationFooter } from './OrganizationFooter'
import { PublicLayout } from './PublicLayout'
import { PageOutlet } from './PageOutlet'
import { UserMenu } from './UserMenu'

const { Header, Sider, Content } = Layout

function menuForRole(role: UserRole) {
  switch (role) {
    case 'CASHIER':
      return [
        { key: '/cashier', icon: <WalletOutlined />, label: <Link to="/cashier">Tra cứu và thu tiền</Link> },
        { key: '/cashier/refunds', icon: <RollbackOutlined />, label: <Link to="/cashier/refunds">Hoàn tiền</Link> },
        { key: '/ledger', icon: <ProfileOutlined />, label: <Link to="/ledger">Sổ thu chi</Link> },
        { key: '/profile', icon: <UserOutlined />, label: <Link to="/profile">Hồ sơ</Link> },
      ]
    case 'CHECKIN':
      return [
        { key: '/check-in', icon: <CheckCircleOutlined />, label: <Link to="/check-in">Check-in</Link> },
        { key: '/profile', icon: <UserOutlined />, label: <Link to="/profile">Hồ sơ</Link> },
      ]
    case 'ADMIN':
      return [
        { key: '/admin', icon: <DashboardOutlined />, label: <Link to="/admin">Tổng quan</Link> },
        { key: '/admin/events', icon: <CalendarOutlined />, label: <Link to="/admin/events">Sự kiện</Link> },
        { key: '/admin/categories', icon: <TagsOutlined />, label: <Link to="/admin/categories">Danh mục</Link> },
        { key: '/admin/users', icon: <TeamOutlined />, label: <Link to="/admin/users">Người dùng</Link> },
        { key: '/ledger', icon: <ProfileOutlined />, label: <Link to="/ledger">Sổ thu chi</Link> },
        { key: '/check-in', icon: <CheckCircleOutlined />, label: <Link to="/check-in">Check-in</Link> },
        { key: '/profile', icon: <UserOutlined />, label: <Link to="/profile">Hồ sơ</Link> },
      ]
    default:
      return []
  }
}

function selectedKey(pathname: string, role: UserRole): string {
  const items = menuForRole(role)
  const match = items
    .map((i) => i.key)
    .filter((k) => pathname === k || pathname.startsWith(`${k}/`))
    .sort((a, b) => b.length - a.length)[0]
  return match || items[0]?.key || '/'
}

/** Người tham gia dùng khung công khai; các vai trò nội bộ dùng khung có menu bên. */
export function AppLayout() {
  const { user } = useAuth()
  return user!.role === 'ATTENDEE' ? <PublicLayout /> : <StaffLayout role={user!.role} />
}

function StaffLayout({ role }: { role: UserRole }) {
  const location = useLocation()

  return (
    <Layout style={{ minHeight: '100vh' }}>
      {/* Nút mở menu nằm trong thanh đầu trang (cao 64px) để không che tiêu đề ở màn hình hẹp. */}
      <Sider breakpoint="lg" collapsedWidth={0} width={220} zeroWidthTriggerStyle={{ top: 12 }}>
        <Link to="/" className="brand" style={{ display: 'block', padding: '18px 24px', color: '#fff' }}>
          EventHub
        </Link>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={[selectedKey(location.pathname, role)]}
          items={menuForRole(role)}
        />
      </Sider>
      <Layout style={{ minWidth: 0 }}>
        <Header
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'flex-end',
            paddingInline: 24,
            borderBottom: '1px solid var(--eh-line)',
            lineHeight: 'normal',
          }}
        >
          <UserMenu />
        </Header>
        <Content className="page" style={{ maxWidth: 1360, margin: 0 }}>
          <PageOutlet />
        </Content>
        <OrganizationFooter />
      </Layout>
    </Layout>
  )
}
