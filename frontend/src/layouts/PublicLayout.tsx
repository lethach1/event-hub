import { MenuOutlined } from '@ant-design/icons'
import { Button, Drawer, Input } from 'antd'
import { useState } from 'react'
import { Link, NavLink, useLocation, useNavigate, useSearchParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import type { UserRole } from '../types/enums'
import { OrganizationFooter } from './OrganizationFooter'
import { PageOutlet } from './PageOutlet'
import { UserMenu } from './UserMenu'

const roleLinks: Record<UserRole, { to: string; label: string }> = {
  ATTENDEE: { to: '/my-tickets', label: 'Vé của tôi' },
  CASHIER: { to: '/cashier', label: 'Thu ngân' },
  CHECKIN: { to: '/check-in', label: 'Check-in' },
  ADMIN: { to: '/admin', label: 'Quản trị' },
}

export function PublicLayout() {
  const { user } = useAuth()
  const [menuOpen, setMenuOpen] = useState(false)
  const links = [{ to: '/events', label: 'Sự kiện' }, ...(user ? [roleLinks[user.role]] : [])]
  const closeMenu = () => setMenuOpen(false)

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      <header className="public-header">
        <div className="public-header-inner">
          <Button
            className="only-mobile"
            type="text"
            icon={<MenuOutlined />}
            aria-label="Mở menu"
            onClick={() => setMenuOpen(true)}
          />
          <Link to="/" className="brand">
            EventHub
          </Link>
          <nav className="public-nav only-desktop" aria-label="Menu chính">
            {links.map((l) => (
              <NavLink key={l.to} to={l.to}>
                {l.label}
              </NavLink>
            ))}
          </nav>
          <div className="public-search only-desktop">
            <EventSearch />
          </div>
          <div className="header-end">
            {user ? (
              <UserMenu />
            ) : (
              <>
                <Link to="/login">
                  <Button type="text">Đăng nhập</Button>
                </Link>
                <Link to="/register">
                  <Button>Đăng ký</Button>
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      <Drawer title="EventHub" placement="left" size={280} open={menuOpen} onClose={closeMenu}>
        <div style={{ display: 'grid', gap: 20 }}>
          <EventSearch onDone={closeMenu} />
          {links.map((l) => (
            <Link key={l.to} to={l.to} onClick={closeMenu}>
              {l.label}
            </Link>
          ))}
        </div>
      </Drawer>

      <main className="page" style={{ flex: 1 }}>
        <PageOutlet />
      </main>
      <OrganizationFooter />
    </div>
  )
}

function EventSearch({ onDone }: { onDone?: () => void }) {
  const navigate = useNavigate()
  const location = useLocation()
  const [params] = useSearchParams()
  const current = location.pathname === '/events' ? (params.get('q') ?? '') : ''

  return (
    <Input.Search
      key={current}
      defaultValue={current}
      placeholder="Tìm sự kiện theo tên"
      aria-label="Tìm sự kiện theo tên"
      allowClear
      onSearch={(value, _, info) => {
        const q = value.trim()
        if (info?.source === 'clear' && !current) return
        navigate(q ? `/events?q=${encodeURIComponent(q)}` : '/events')
        onDone?.()
      }}
    />
  )
}
