import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],

  server: {
    proxy: {
      // Any request starting with /api is forwarded to the Spring Boot backend.
      // The browser sees it as same-origin (localhost:5173), so cookies are
      // sent without cross-origin complications during development.
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true, // rewrites the Host header to match the target
        secure: false,      // allows proxying to HTTP (non-HTTPS) in dev
      },
    },
  },
})
