import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// 브라우저는 한 주소만 사용한다. /api 요청만 Spring 서버로 넘긴다.
const proxy = { '/api': process.env.SHOP_API || 'http://127.0.0.1:8080' }

export default defineConfig({
  plugins: [react()],
  server: { host: '127.0.0.1', cors: false, proxy },
  preview: { host: '127.0.0.1', cors: false, proxy },
})
