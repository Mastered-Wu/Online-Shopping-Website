import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// 开发期通过代理转发到后端，避免 CORS；生产由部署层统一反向代理 /api
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8080',
        changeOrigin: true,
      },
    },
  },
})
