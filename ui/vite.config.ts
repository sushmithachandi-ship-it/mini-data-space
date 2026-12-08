import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Only used for `npm run dev` (outside Docker). In Docker, nginx.conf does the same routing.
const connector = (name: string, port: number) => ({
  target: `http://localhost:${port}`,
  rewrite: (path: string) => path.replace(new RegExp(`^/api/${name}`), ''),
})

export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api/supplier': connector('supplier', 8081),
      '/api/bmw': connector('bmw', 8082),
      '/api/startup': connector('startup', 8083),
    },
  },
})
