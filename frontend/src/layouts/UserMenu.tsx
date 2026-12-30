import { LogoutOutlined, ProfileOutlined } from '@ant-design/icons'
import { Avatar, Dropdown } from 'antd'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { roleLabels } from '../utils/labels'

export function UserMenu() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  if (!user) return null

  return (
    <Dropdown
      trigger={['click']}
      menu={{
        items: [
          { key: 'profile', icon: <ProfileOutlined />, label: 'Hồ sơ', onClick: () => navigate('/profile') },
          {
            key: 'logout',
            icon: <LogoutOutlined />,
            label: 'Đăng xuất',
            onClick: logout,
          },
        ],
      }}
    >
      <button type="button" className="user-trigger" aria-label={`Tài khoản ${user.fullName}`}>
        <Avatar style={{ background: '#0f4c5c', flexShrink: 0 }}>{user.fullName.charAt(0).toUpperCase()}</Avatar>
        <span className="only-desktop" style={{ display: 'grid', lineHeight: 1.3, minWidth: 0 }}>
          <span className="user-name">{user.fullName}</span>
          <span className="muted" style={{ fontSize: 13 }}>
            {roleLabels[user.role]}
          </span>
        </span>
      </button>
    </Dropdown>
  )
}
