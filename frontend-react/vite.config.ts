import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { defineConfig } from 'vitest/config'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: { port: 5500 },
  preview: { port: 5500 },
  // Pruebas (npm test). Cada archivo de componentes/contexto declara su entorno con "// @vitest-environment jsdom".
  test: { include: ['src/**/*.test.{ts,tsx}'] },
})
