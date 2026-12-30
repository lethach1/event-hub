import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { ConfigProvider, App as AntApp } from 'antd'
import viVN from 'antd/locale/vi_VN'
import dayjs from 'dayjs'
import 'dayjs/locale/vi'
import '@fontsource/be-vietnam-pro/400.css'
import '@fontsource/be-vietnam-pro/500.css'
import '@fontsource/be-vietnam-pro/600.css'
import '@fontsource/be-vietnam-pro/700.css'
import { AuthProvider } from './auth/AuthContext'
import type { ApiError } from './types/api'
import { appTheme } from './theme'
import App from './App'
import './index.css'

dayjs.locale('vi')

// message/Modal gọi tĩnh nằm ngoài cây React nên phải nạp theme riêng.
ConfigProvider.config({
  holderRender: (children) => (
    <ConfigProvider locale={viVN} theme={appTheme}>
      {children}
    </ConfigProvider>
  ),
})

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      // Lỗi 4xx thử lại cũng không đổi kết quả.
      retry: (count, error) => {
        const status = (error as unknown as ApiError).status
        return count < 1 && (status == null || status >= 500)
      },
      refetchOnWindowFocus: false,
      networkMode: 'always',
    },
    // Mất mạng phải báo lỗi ngay. Mặc định thư viện giữ lệnh lại rồi tự gửi khi có mạng: phiếu thu, check-in
    // có thể chạy lúc khách đã rời đi.
    mutations: { networkMode: 'always' },
  },
})

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <ConfigProvider locale={viVN} theme={appTheme}>
      <AntApp>
        <QueryClientProvider client={queryClient}>
          <AuthProvider>
            <App />
          </AuthProvider>
        </QueryClientProvider>
      </AntApp>
    </ConfigProvider>
  </StrictMode>,
)
