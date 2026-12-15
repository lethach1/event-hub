import { Avatar, Button, Dropdown, Input, Layout, Space, Typography } from 'antd'
import { Link, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'

const { Header, Content, Footer } = Layout

export function PublicLayout() {
  const { isAuthenticated, user, logout } = useAuth()
  const navigate = useNavigate()

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Header
        style={{
          background: '#001529',
          display: 'flex',
          alignItems: 'center',
          gap: 16,
          paddingInline: 24,
        }}
      >
        <Link to="/" style={{ color: '#fff', fontWeight: 700, fontSize: 18, whiteSpace: 'nowrap' }}>
          EventHub
        </Link>
        <Input.Search
          placeholder="Tìm sự kiện..."
          allowClear
          onSearch={(q) => navigate(q ? `/su-kien?q=${encodeURIComponent(q)}` : '/su-kien')}
          style={{ maxWidth: 360 }}
        />
        <div style={{ flex: 1 }} />
        <Space>
          <Link to="/su-kien" style={{ color: '#fff' }}>
            Sự kiện
          </Link>
          {isAuthenticated ? (
            <Dropdown
              menu={{
                items: [
                  { key: 'profile', label: <Link to="/ho-so">Hồ sơ</Link> },
                  ...(user?.role === 'ATTENDEE'
                    ? [{ key: 'tickets', label: <Link to="/ve-cua-toi">Vé của tôi</Link> }]
                    : []),
                  { type: 'divider' as const },
                  { key: 'logout', label: 'Đăng xuất', onClick: () => logout() },
                ],
              }}
            >
              <Space style={{ cursor: 'pointer', color: '#fff' }}>
                <Avatar size="small">{user?.fullName?.[0]}</Avatar>
                <span>{user?.fullName}</span>
              </Space>
            </Dropdown>
          ) : (
            <>
              <Link to="/dang-nhap">
                <Button>Đăng nhập</Button>
              </Link>
              <Link to="/dang-ky">
                <Button type="primary">Đăng ký</Button>
              </Link>
            </>
          )}
        </Space>
      </Header>
      <Content style={{ padding: 24, maxWidth: 1200, width: '100%', margin: '0 auto' }}>
        <Outlet />
      </Content>
      <Footer style={{ textAlign: 'center' }}>
        <Typography.Text type="secondary">EventHub · Đơn vị tổ chức sự kiện</Typography.Text>
      </Footer>
    </Layout>
  )
}
