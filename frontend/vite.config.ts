import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

const backend = {
  http: 'http://localhost:5000',
}

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: backend.http, changeOrigin: false },
      '/hubs': { target: backend.http, changeOrigin: false, ws: true },
      '/health': { target: backend.http, changeOrigin: false },
    },
  },
})
