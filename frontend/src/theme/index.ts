import type { ThemeConfig } from 'antd'

/** Bảng màu và chữ theo DESIGN.md; giá trị trùng với biến CSS trong index.css. */
export const appTheme: ThemeConfig = {
  token: {
    fontFamily: "'Be Vietnam Pro', system-ui, sans-serif",
    fontSize: 15,
    borderRadius: 6,
    colorPrimary: '#c2410c',
    colorLink: '#0f4c5c',
    colorLinkHover: '#9a3412',
    colorSuccess: '#2e7d32',
    colorWarning: '#b7791f',
    colorError: '#b3261e',
    colorInfo: '#57534e',
    // Màu nền tự suy ra từ các tông trầm này bị xám đục, chữ khó đọc nên khai báo rõ.
    colorSuccessBg: '#e8f3e9',
    colorSuccessBorder: '#b7d8b9',
    colorWarningBg: '#fff4e5',
    colorWarningBorder: '#f0d3a5',
    colorErrorBg: '#fdecea',
    colorErrorBorder: '#f1bdb8',
    colorInfoBg: '#f5f2ed',
    colorInfoBorder: '#d6d0c6',
    colorText: '#1c1917',
    colorTextSecondary: '#6b645c',
    colorTextDescription: '#6b645c',
    colorBorder: '#d6d0c6',
    colorBorderSecondary: '#e7e2da',
    colorBgLayout: '#faf8f5',
  },
  components: {
    Layout: {
      siderBg: '#0f4c5c',
      triggerBg: '#0f4c5c',
      headerBg: '#ffffff',
      bodyBg: '#faf8f5',
    },
    Menu: {
      darkItemBg: '#0f4c5c',
      darkItemColor: '#ffffff',
      darkItemSelectedBg: '#0a3743',
    },
    Table: { headerBg: '#f5f2ed' },
  },
}
