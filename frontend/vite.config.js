import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In development the scanner API is proxied so the browser sees a single origin (no CORS),
// matching the Nginx layout used in deployment.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: process.env.SCANNER_URL || 'http://localhost:8080', changeOrigin: false },
    },
  },
  build: {
    outDir: 'dist',
    sourcemap: false,
  },
});
