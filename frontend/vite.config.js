import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5104,
    proxy: {
      '/api/sesiones': {
        target: 'http://localhost:8109',
      },
      '/api': 'http://localhost:8104',
    },
  },
})
