import {
  CalendarOutlined,
  CheckCircleOutlined,
  DashboardOutlined,
  LogoutOutlined,
  ProfileOutlined,
  TagsOutlined,
  TeamOutlined,
  TransactionOutlined,
  UserOutlined,
  WalletOutlined,
} from '@ant-design/icons'
import { Avatar, Dropdown, Layout, Menu, Typography } from 'antd'
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import type { UserRole } from '../types/enums'

const { Header, Sider, Content, Footer } = Layout

function menuForRole(role: UserRole) {
  switch (role) {
    case 'ATTENDEE':
      return [
        { key: '/', icon: <DashboardOutlined />, label: <Link to="/">Trang chủ</Link> },
        { key: '/su-kien', icon: <CalendarOutlined />, label: <Link to="/su-kien">Sự kiện</Link> },
        { key: '/ve-cua-toi', icon: <CheckCircleOutlined />, label: <Link to="/ve-cua-toi">Vé của tôi</Link> },
        { key: '/ho-so', icon: <ProfileOutlined />, label: <Link to="/ho-so">Hồ sơ</Link> },
      ]
    case 'CASHIER':
      return [
        { key: '/thu-ngan', icon: <WalletOutlined />, label: <Link to="/thu-ngan">Tra cứu / chờ thu</Link> },
        { key: '/thu-ngan/hoan-tien', icon: <TransactionOutlined />, label: <Link to="/thu-ngan/hoan-tien">Hoàn tiền</Link> },
        { key: '/so-thu-chi', icon: <TransactionOutlined />, label: <Link to="/so-thu-chi">Sổ thu chi</Link> },
        { key: '/ho-so', icon: <ProfileOutlined />, label: <Link to="/ho-so">Hồ sơ</Link> },
      ]
    case 'CHECKIN':
      return [
        { key: '/check-in', icon: <CheckCircleOutlined />, label: <Link to="/check-in">Check-in</Link> },
        { key: '/ho-so', icon: <ProfileOutlined />, label: <Link to="/ho-so">Hồ sơ</Link> },
      ]
    case 'ADMIN':
      return [
        { key: '/quan-tri', icon: <DashboardOutlined />, label: <Link to="/quan-tri">Dashboard</Link> },
        { key: '/quan-tri/su-kien', icon: <CalendarOutlined />, label: <Link to="/quan-tri/su-kien">Sự kiện</Link> },
        { key: '/quan-tri/danh-muc', icon: <TagsOutlined />, label: <Link to="/quan-tri/danh-muc">Danh mục</Link> },
        { key: '/quan-tri/nguoi-dung', icon: <TeamOutlined />, label: <Link to="/quan-tri/nguoi-dung">Người dùng</Link> },
        { key: '/so-thu-chi', icon: <TransactionOutlined />, label: <Link to="/so-thu-chi">Sổ thu chi</Link> },
        { key: '/check-in', icon: <CheckCircleOutlined />, label: <Link to="/check-in">Check-in</Link> },
        { key: '/ho-so', icon: <UserOutlined />, label: <Link to="/ho-so">Hồ sơ</Link> },
      ]
    default:
      return []
  }
}

function selectedKey(pathname: string, role: UserRole): string {
  const items = menuForRole(role)
  const match = items
    .map((i) => i.key)
    .filter((k) => pathname === k || (k !== '/' && pathname.startsWith(k)))
    .sort((a, b) => b.length - a.length)[0]
  return match || items[0]?.key || '/'
}

export function AppLayout() {
  const { user, logout } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const role = user!.role
  const items = menuForRole(role)

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider breakpoint="lg" collapsedWidth={0} theme="dark">
        <div style={{ color: '#fff', fontWeight: 700, padding: 16, fontSize: 18 }}>EventHub</div>
        <Menu theme="dark" mode="inline" selectedKeys={[selectedKey(location.pathname, role)]} items={items} />
      </Sider>
      <Layout>
        <Header
          style={{
            background: '#fff',
            display: 'flex',
            justifyContent: 'flex-end',
            alignItems: 'center',
            paddingInline: 24,
          }}
        >
          <Dropdown
            trigger={['click']}
            menu={{
              items: [
                {
                  key: 'profile',
                  icon: <ProfileOutlined />,
                  label: 'Hồ sơ',
                  onClick: () => navigate('/ho-so'),
                },
                {
                  key: 'logout',
                  icon: <LogoutOutlined />,
                  label: 'Đăng xuất',
                  onClick: () => {
                    logout()
                    navigate('/dang-nhap')
                  },
                },
              ],
            }}
          >
            <span style={{ display: 'inline-flex', cursor: 'pointer' }}>
              <SpaceUser name={user!.fullName} role={role} />
            </span>
          </Dropdown>
        </Header>
        <Content style={{ margin: 24 }}>
          <div style={{ background: '#fff', padding: 24, borderRadius: 8, minHeight: 360 }}>
            <Outlet />
          </div>
        </Content>
        <Footer style={{ textAlign: 'center' }}>
          <Typography.Text type="secondary">EventHub · Đơn vị tổ chức sự kiện</Typography.Text>
        </Footer>
      </Layout>
    </Layout>
  )
}

function SpaceUser({ name, role }: { name: string; role: string }) {
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 8, cursor: 'pointer' }}>
      <Avatar>{name[0]}</Avatar>
      <div style={{ lineHeight: 1.2 }}>
        <div>{name}</div>
        <Typography.Text type="secondary" style={{ fontSize: 12 }}>
          {role}
        </Typography.Text>
      </div>
    </div>
  )
}
