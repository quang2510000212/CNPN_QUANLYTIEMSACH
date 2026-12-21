import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: { port: 5173, strictPort: true },
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test/guardLateWork.js', './src/test/setup.js'],
    coverage: {
      provider: 'v8',
      reporter: ['text', 'text-summary', 'html', 'lcov'],
      reportsDirectory: './coverage',
      skipFull: false,
      // KAN-143: đo các thư mục logic dùng chung; mục tiêu >= 70% dòng cho từng thư mục.
      include: ['src/auth/**', 'src/api/**', 'src/utils/**', 'src/hooks/**'],
      exclude: ['src/**/*.test.{js,jsx}'],
      thresholds: {
        'src/auth/**': { lines: 70 },
        'src/api/**': { lines: 70 },
        'src/utils/**': { lines: 70 },
        'src/hooks/**': { lines: 70 },
      },
    },
  },
})
