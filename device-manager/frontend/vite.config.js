import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    // 5173/5174 被本机其他服务占用，固定使用 5200
    port: 5200,
    strictPort: true,
    // 同时监听 IPv4，避免 localhost 解析到 127.0.0.1 时连不上
    host: '127.0.0.1',
    proxy: {
      // 将 /api 代理到本地后端服务
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
