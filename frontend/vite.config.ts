import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

export default defineConfig(({ mode }) => {
  // Đổi địa chỉ backend khi cổng 8080 đang bận: đặt VITE_PROXY_TARGET trong .env.local
  const env = loadEnv(mode, process.cwd())
  const target = env.VITE_PROXY_TARGET || 'http://localhost:8080'
  const proxy = { '/api': target, '/files': target }
  return {
    plugins: [react()],
    // Cổng bận thì báo lỗi thay vì tự nhảy cổng, vì backend chỉ cho phép đăng nhập từ địa chỉ đã khai báo
    server: { port: 5173, strictPort: true, proxy },
    // Cho phép mở bản build qua Cloudflare Tunnel; tên miền riêng đặt bằng VITE_ALLOWED_HOST
    preview: {
      port: 5173,
      strictPort: true,
      proxy,
      allowedHosts: ['.trycloudflare.com', ...(env.VITE_ALLOWED_HOST ? [env.VITE_ALLOWED_HOST] : [])],
    },
  }
})
